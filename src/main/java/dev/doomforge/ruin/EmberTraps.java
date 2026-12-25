package dev.doomforge.ruin;

import dev.doomforge.rival.Arena;
import dev.doomforge.ruin.core.TrapPlan;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;

/** Puts and settles the blocks that people the ruins. */
public final class EmberTraps {
    private EmberTraps() {
    }

    /**
     * Also from world generation. With an arena it holds a guardian and arms itself again until it is spent. In a
     * cell of air it is a handful of embers on the floor; where there is a floor block, it takes its place.
     */
    public static void place(ServerLevelAccessor level, BlockPos pos, TrapPlan plan, @Nullable Arena arena) {
        boolean sunk = level.getBlockState(pos).isCollisionShapeFullBlock(level, pos);
        level.setBlock(pos, RuinRegistry.EMBER_TRAP.get().defaultBlockState().setValue(EmberTrapBlock.SUNK, sunk),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (level.getBlockEntity(pos) instanceof EmberTrapEntity trap) {
            trap.arm(plan, arena);
        }
    }

    /** The guardian that came out of here is dead: it never comes back. */
    public static void spend(ServerLevel level, BlockPos trap) {
        if (level.getBlockEntity(trap) instanceof EmberTrapEntity entity) {
            entity.spend();
        }
    }
}
