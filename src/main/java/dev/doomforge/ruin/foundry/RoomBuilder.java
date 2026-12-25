package dev.doomforge.ruin.foundry;

import dev.doomforge.DoomForge;
import dev.doomforge.rival.Arena;
import dev.doomforge.ruin.EmberTraps;
import dev.doomforge.ruin.Steles;
import dev.doomforge.ruin.core.TrapPlan;
import dev.doomforge.ruin.foundry.core.Cell;
import dev.doomforge.ruin.foundry.core.Garrison;
import dev.doomforge.ruin.foundry.core.Room;
import dev.doomforge.ruin.foundry.core.RoomKind;
import dev.doomforge.ruin.foundry.core.Rooms;
import dev.doomforge.ruin.foundry.core.Stash;
import java.util.List;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Turns the drawing of a room into blocks, all of it or the part inside a chunk. */
public final class RoomBuilder {
    /** Who lives in the rooms and what is written in them, both of other parts of the mod. */
    public interface Dressing {
        Dressing REAL = new Dressing() {
            @Override
            public void trap(ServerLevelAccessor level, BlockPos pos, TrapPlan plan, @Nullable Arena arena) {
                EmberTraps.place(level, pos, plan, arena);
            }

            @Override
            public void stele(ServerLevelAccessor level, BlockPos pos, Direction facing, String text) {
                Steles.place(level, pos, facing, text);
            }
        };

        void trap(ServerLevelAccessor level, BlockPos pos, TrapPlan plan, @Nullable Arena arena);

        void stele(ServerLevelAccessor level, BlockPos pos, Direction facing, String text);
    }

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final Room room;
    private final BlockPos origin;
    private final List<BlockPos> crucibles;
    private final BlockPos door;
    private final Dressing dressing;

    /**
     * @param origin    where the feet are in the middle of the entrance, on the upper floor
     * @param crucibles both, for the door
     * @param door      its heart, for the crucibles
     */
    RoomBuilder(Room room, BlockPos origin, List<BlockPos> crucibles, BlockPos door, Dressing dressing) {
        this.room = room;
        this.origin = origin;
        this.crucibles = crucibles;
        this.door = door;
        this.dressing = dressing;
    }

    static BoundingBox box(Room room, BlockPos origin) {
        Rooms.Box b = Rooms.box(room);
        return new BoundingBox(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())
                .moved(origin.getX(), origin.getY(), origin.getZ());
    }

    static BlockPos at(BlockPos origin, int[] place) {
        return origin.offset(place[0], place[1], place[2]);
    }

    /** What is inside {@code part}. What comes out never depends on in how many parts it is built. */
    void build(ServerLevelAccessor level, BoundingBox part) {
        BoundingBox box = box(room, origin);
        int minX = Math.max(box.minX(), part.minX());
        int minY = Math.max(box.minY(), part.minY());
        int minZ = Math.max(box.minZ(), part.minZ());
        int wide = Math.min(box.maxX(), part.maxX()) - minX + 1;
        int tall = Math.min(box.maxY(), part.maxY()) - minY + 1;
        int deep = Math.min(box.maxZ(), part.maxZ()) - minZ + 1;
        if (wide <= 0 || tall <= 0 || deep <= 0) {
            return;
        }
        // The drawing goes over the same place several times: only the last word is built.
        Cell[] cells = new Cell[wide * tall * deep];
        Rooms.draw(room, (x, y, z, cell) -> {
            int a = origin.getX() + x - minX;
            int b = origin.getY() + y - minY;
            int c = origin.getZ() + z - minZ;
            if (a >= 0 && a < wide && b >= 0 && b < tall && c >= 0 && c < deep) {
                cells[(b * deep + c) * wide + a] = cell;
            }
        });
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] != null) {
                pos.set(minX + i % wide, minY + i / (wide * deep), minZ + i / wide % deep);
                level.setBlock(pos, Palette.of(cells[i]), FLAGS);
            }
        }
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] != null) {
                pos.set(minX + i % wide, minY + i / (wide * deep), minZ + i / wide % deep);
                finish(level, pos.immutable(), cells[i]);
            }
        }
    }

    private void finish(ServerLevelAccessor level, BlockPos pos, Cell cell) {
        switch (cell.mat().shape) {
            case BARS, WALL, STAIRS -> join(level, pos);
            default -> {
            }
        }
        switch (cell.mat()) {
            case CHEST -> RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(Mth.getSeed(pos)), pos,
                    ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID,
                            "chests/" + Stash.values()[cell.data()].id())));
            case TRAP -> dressing.trap(level, pos, Garrison.values()[cell.data()].plan,
                    room.kind() == RoomKind.HALL ? arena(pos) : null);
            case STELE -> dressing.stele(level, pos, Palette.direction(cell.side()), "foundry_" + cell.data());
            case CRUCIBLE -> {
                if (level.getBlockEntity(pos) instanceof CrucibleEntity crucible) {
                    crucible.setDoor(door);
                }
            }
            case DOOR -> {
                if (level.getBlockEntity(pos) instanceof FoundryDoorEntity heart) {
                    heart.bind(crucibles, box(room, origin));
                }
            }
            default -> {
            }
        }
    }

    private static void join(ServerLevelAccessor level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockState joined = Block.updateFromNeighbourShapes(state, level, pos);
        if (joined != state) {
            level.setBlock(pos, joined, FLAGS);
        }
        // Its neighbour in the next chunk may not be there yet: Minecraft looks again when both are.
        boolean edge = (pos.getX() & 15) % 15 == 0 || (pos.getZ() & 15) % 15 == 0;
        if (edge && !(level instanceof ServerLevel)) {
            level.getChunk(pos).markPosForPostprocessing(pos);
        }
    }

    private Arena arena(BlockPos trap) {
        Rooms.HallMarks marks = Rooms.marks(room);
        return new Arena(trap, at(origin, marks.centre()), marks.radius(), at(origin, marks.outside()),
                marks.pillars().stream().map(foot -> at(origin, foot)).toList());
    }

    /** Every room at once, for commands and tests. */
    public static void buildAll(ServerLevelAccessor level, List<Room> rooms, BlockPos origin, Dressing dressing) {
        for (FoundryPiece piece : FoundryPiece.of(rooms, origin)) {
            piece.builder(dressing).build(level, piece.getBoundingBox());
        }
    }

    static List<BlockPos> crucibles(List<Room> rooms, BlockPos origin) {
        return rooms.stream().filter(r -> r.kind() == RoomKind.CRUCIBLE).map(r -> at(origin, Rooms.crucible(r))).toList();
    }

    @Nullable
    static BlockPos door(List<Room> rooms, BlockPos origin) {
        Stream<Room> halls = rooms.stream().filter(r -> r.kind() == RoomKind.HALL);
        return halls.findFirst().map(r -> at(origin, Rooms.doorHeart(r))).orElse(null);
    }
}
