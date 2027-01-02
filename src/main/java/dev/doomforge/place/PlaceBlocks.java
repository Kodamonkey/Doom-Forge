package dev.doomforge.place;

import dev.doomforge.deep.DeepRegistry;
import dev.doomforge.place.core.Box;
import dev.doomforge.place.core.Part;
import dev.doomforge.place.core.PlacePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The blocks that a drawing is made of: the iron and the embers of the Deep Forge, which nobody can break. */
public final class PlaceBlocks {
    /** Nobody needs to be told of each block, and nothing next to it changes with it. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private PlaceBlocks() {
    }

    public static BlockState state(Part part) {
        return switch (part) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case PLATE -> DeepRegistry.PLATE.get().defaultBlockState();
            case TILE -> DeepRegistry.TILE.get().defaultBlockState();
            case TRIM -> DeepRegistry.TRIM.get().defaultBlockState();
            case BRICK -> DeepRegistry.BRICK.get().defaultBlockState();
            case IRON -> DeepRegistry.IRON.get().defaultBlockState();
            case RIB -> DeepRegistry.RIB.get().defaultBlockState();
            case EMBERS -> DeepRegistry.EMBERS.get().defaultBlockState();
        };
    }

    /**
     * Puts back every block that is not as it is drawn, and takes away what does not belong there. Also what a lesson
     * left, or a drawing that was another in the version that made the ground. It waits for the ground to be there.
     */
    public static void restore(ServerLevel level, PlacePlan plan) {
        Box all = plan.bounds();
        for (BlockPos pos : BlockPos.betweenClosed(all.minX(), all.minY(), all.minZ(), all.maxX(), all.maxY(), all.maxZ())) {
            BlockState wanted = state(plan.at(pos.getX(), pos.getY(), pos.getZ()));
            if (level.getBlockState(pos) != wanted) {
                level.setBlock(pos, wanted, QUIETLY);
            }
        }
    }
}
