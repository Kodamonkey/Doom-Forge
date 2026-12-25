package dev.doomforge.progress;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Holds nothing. It is here because a block only animates next to the player, and the smoke of a cold forge has
 * to be seen from as far as its chunk is.
 */
public final class ForgeBlockEntity extends BlockEntity {
    private static final int TICKS_PER_PUFF = 7;
    private static final double RISE = 0.17;

    public ForgeBlockEntity(BlockPos pos, BlockState state) {
        super(ProgressRegistry.FORGE_ENTITY.get(), pos, state);
    }

    /** Client only. */
    static void smoke(Level level, BlockPos pos, BlockState state, ForgeBlockEntity forge) {
        if ((level.getGameTime() + pos.hashCode()) % TICKS_PER_PUFF == 0) {
            level.addAlwaysVisibleParticle(ProgressRegistry.FORGE_SMOKE.get(), true,
                    pos.getX() + 0.35 + level.random.nextDouble() * 0.3, pos.getY() + 0.9,
                    pos.getZ() + 0.35 + level.random.nextDouble() * 0.3, 0, RISE, 0);
        }
    }
}
