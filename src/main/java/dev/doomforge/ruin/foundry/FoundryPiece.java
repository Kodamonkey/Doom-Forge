package dev.doomforge.ruin.foundry;

import dev.doomforge.ruin.foundry.core.Room;
import dev.doomforge.ruin.foundry.core.RoomKind;
import dev.doomforge.ruin.foundry.core.Side;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/** One room in the world. It writes down all it needs, so changing the layout never breaks one half built. */
public final class FoundryPiece extends StructurePiece implements PieceBeardifierModifier {
    private final Room room;
    private final BlockPos origin;
    private final List<BlockPos> crucibles;
    @Nullable
    private final BlockPos door;

    private FoundryPiece(Room room, BlockPos origin, List<BlockPos> crucibles, @Nullable BlockPos door) {
        super(FoundryWorldgen.PIECE.get(), 0, RoomBuilder.box(room, origin));
        this.room = room;
        this.origin = origin;
        this.crucibles = crucibles;
        this.door = door;
    }

    static List<FoundryPiece> of(List<Room> rooms, BlockPos origin) {
        List<BlockPos> crucibles = RoomBuilder.crucibles(rooms, origin);
        BlockPos door = RoomBuilder.door(rooms, origin);
        return rooms.stream().map(room -> new FoundryPiece(room, origin, crucibles, door)).toList();
    }

    FoundryPiece(CompoundTag tag) {
        super(FoundryWorldgen.PIECE.get(), tag);
        Set<Side> exits = EnumSet.noneOf(Side.class);
        for (Side side : Side.values()) {
            if ((tag.getInt("exits") >> side.ordinal() & 1) != 0) {
                exits.add(side);
            }
        }
        room = new Room(value(RoomKind.values(), tag.getString("room"), RoomKind.GALLERY), tag.getBoolean("lower"),
                tag.getInt("cx"), tag.getInt("cz"), value(Side.values(), tag.getString("in"), Side.NORTH), exits,
                tag.getInt("rise"), tag.getLong("seed"));
        origin = BlockPos.of(tag.getLong("origin"));
        crucibles = Arrays.stream(tag.getLongArray("crucibles")).mapToObj(BlockPos::of).toList();
        door = tag.contains("door") ? BlockPos.of(tag.getLong("door")) : null;
    }

    private static <E extends Enum<E>> E value(E[] all, String name, E otherwise) {
        return Stream.of(all).filter(e -> e.name().equals(name)).findFirst().orElse(otherwise);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("room", room.kind().name());
        tag.putBoolean("lower", room.lower());
        tag.putInt("cx", room.cx());
        tag.putInt("cz", room.cz());
        tag.putString("in", room.in().name());
        tag.putInt("exits", room.exits().stream().mapToInt(side -> 1 << side.ordinal()).sum());
        tag.putInt("rise", room.rise());
        tag.putLong("seed", room.seed());
        tag.putLong("origin", origin.asLong());
        tag.put("crucibles", new LongArrayTag(crucibles.stream().mapToLong(BlockPos::asLong).toArray()));
        if (door != null) {
            tag.putLong("door", door.asLong());
        }
    }

    public Room room() {
        return room;
    }

    public BlockPos origin() {
        return origin;
    }

    RoomBuilder builder(RoomBuilder.Dressing dressing) {
        return new RoomBuilder(room, origin, crucibles, door, dressing);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pos) {
        builder(RoomBuilder.Dressing.REAL).build(level, box);
    }

    /** What is under the ground sits in solid rock, whatever caves there were; the building on top, on level ground. */
    @Override
    public BoundingBox getBeardifierBox() {
        if (room.kind() != RoomKind.ENTRANCE) {
            return boundingBox;
        }
        return new BoundingBox(boundingBox.minX(), origin.getY() + room.rise(), boundingBox.minZ(),
                boundingBox.maxX(), boundingBox.maxY(), boundingBox.maxZ());
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return room.kind() == RoomKind.ENTRANCE ? TerrainAdjustment.BEARD_THIN : TerrainAdjustment.ENCAPSULATE;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }
}
