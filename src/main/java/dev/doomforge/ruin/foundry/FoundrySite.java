package dev.doomforge.ruin.foundry;

import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.Murk;
import dev.doomforge.ruin.foundry.core.FoundryLayout;
import dev.doomforge.ruin.foundry.core.Room;
import dev.doomforge.ruin.foundry.core.RoomKind;
import dev.doomforge.ruin.foundry.core.Rooms;
import dev.doomforge.ruin.foundry.core.Side;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

/**
 * Where a foundry fits: its gate on dry and fairly level ground, its rooms deep enough to have rock over them.
 *
 * @param origin where the feet are in the middle of the entrance, on the upper floor
 * @param gate   the ground at the entrance
 */
record FoundrySite(List<Room> rooms, BlockPos origin, BlockPos gate) {
    private static final int LAYOUTS = 16;
    /** Blocks the ground under the building may go up and down. */
    private static final int STEEP = 9;
    /** Rock left over the highest thing of a room. */
    private static final int COVER = 7;
    private static final int LEAST_RISE = 12;
    /** Longer than this, going down is a walk. */
    private static final int MOST_RISE = 52;
    /** Between the lowest thing and the bottom of the world. */
    private static final int UNDER = 8;

    /** Heights of the ground before caves, water left out. Working one out is slow, and the layouts ask for the same ones. */
    private record Ground(GenerationContext context, Map<Long, Integer> known) {
        int at(int x, int z) {
            return known.computeIfAbsent(ChunkPos.asLong(x, z), key -> height(context, x, z, Heightmap.Types.OCEAN_FLOOR_WG));
        }
    }

    /** Asked for one in some hundreds of chunks: the cheap questions go first. */
    static Optional<FoundrySite> find(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        if (Murk.born(x, z) > 0) {
            return Optional.empty();
        }
        int sea = context.chunkGenerator().getSeaLevel();
        Ground land = new Ground(context, new HashMap<>());
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        int sum = 0;
        for (int i = 0; i < 9; i++) {
            // From the middle out: most places that will not do are told apart by the first one.
            int at = (i + 4) % 9;
            int px = x + (at % 3 - 1) * Room.HALF;
            int pz = z + (at / 3 - 1) * Room.HALF;
            int ground = land.at(px, pz);
            if (ground <= sea + 1 || height(context, px, pz, Heightmap.Types.WORLD_SURFACE_WG) != ground) {
                return Optional.empty();
            }
            low = Math.min(low, ground);
            high = Math.max(high, ground);
            if (high - low > STEEP) {
                return Optional.empty();
            }
            sum += ground;
        }
        int ground = Math.round(sum / 9F);
        long seed = context.random().nextLong();
        for (int i = 0; i < LAYOUTS; i++) {
            Optional<FoundrySite> site = fit(land, FoundryLayout.of(seed + i), x, z, ground);
            if (site.isPresent()) {
                return site;
            }
        }
        return Optional.empty();
    }

    private static Optional<FoundrySite> fit(Ground land, FoundryLayout layout, int x, int z, int ground) {
        int roof = Integer.MAX_VALUE;
        for (Room room : layout.rooms()) {
            if (room.kind() == RoomKind.ENTRANCE || room.lower()) {
                continue;
            }
            for (Room.Cell2 cell : room.cells()) {
                for (int i = 0; i < 5; i++) {
                    // Its middle and its corners.
                    int px = x + cell.x() * Room.PITCH + (i == 0 ? 0 : (i & 1) * 2 - 1) * Room.HALF;
                    int pz = z + cell.z() * Room.PITCH + (i == 0 ? 0 : (i - 1 >> 1) * 2 - 1) * Room.HALF;
                    int over = land.at(px, pz);
                    roof = Math.min(roof, over - 1 - COVER);
                    if (ground - (roof - Rooms.box(room).maxY()) > MOST_RISE) {
                        return Optional.empty();
                    }
                }
            }
        }
        // Every room of the upper floor is as high as the others.
        int top = layout.rooms().stream().filter(r -> r.kind() != RoomKind.ENTRANCE && !r.lower())
                .mapToInt(r -> Rooms.box(r).maxY()).max().orElseThrow();
        int floor = Math.min(ground - LEAST_RISE, roof - top);
        int bottom = layout.rooms().stream().mapToInt(r -> Rooms.box(r).minY()).min().orElseThrow();
        if (layout.rooms().stream().anyMatch(room -> foggy(Rooms.box(room), x, floor, z))) {
            return Optional.empty();
        }
        if (floor + bottom < land.context.heightAccessor().getMinBuildHeight() + UNDER) {
            return Optional.empty();
        }
        int rise = ground - floor;
        Room entrance = layout.entrance();
        // The gate looks to where the ground outside is closest to its own.
        Optional<Side> gate = Stream.of(Side.values()).filter(side -> Rooms.gateFits(entrance, side, rise))
                .min(Comparator.comparingInt(side -> {
                    int far = Room.HALF + 5;
                    return Math.abs(land.at(x + side.dx * far, z + side.dz * far) - ground);
                }));
        return gate.map(side -> {
            List<Room> rooms = new ArrayList<>(layout.rooms());
            rooms.set(rooms.indexOf(entrance), entrance.rising(side, rise));
            return new FoundrySite(List.copyOf(rooms), new BlockPos(x, floor, z), new BlockPos(x, ground, z));
        });
    }

    /** Whether the fog the world was made with gets into that room. There is none deep down. */
    private static boolean foggy(Rooms.Box box, int x, int floor, int z) {
        return floor + box.maxY() >= MurkConfig.shape().floor()
                && Murk.born(x + (box.minX() + box.maxX()) / 2, z + (box.minZ() + box.maxZ()) / 2) > 0;
    }

    /** The first free block. */
    private static int height(GenerationContext context, int x, int z, Heightmap.Types type) {
        return context.chunkGenerator().getFirstFreeHeight(x, z, type, context.heightAccessor(), context.randomState());
    }
}
