package dev.doomforge.murk;

import com.mojang.serialization.MapCodec;
import dev.doomforge.config.MurkConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Keeps the fog away while it stands. Goes on the floor or hangs, like the game's own lantern. */
public final class WardLanternBlock extends LanternBlock {
    private static final MapCodec<LanternBlock> CODEC = simpleCodec(WardLanternBlock::new);
    private static final VoxelShape STANDING = Shapes.or(box(3, 0, 3, 13, 12, 13), box(5, 12, 5, 11, 14, 11));
    private static final VoxelShape HANGING_SHAPE = STANDING.move(0, 0.125, 0);
    private static final int WISPS = 40;

    public WardLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<LanternBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HANGING_SHAPE : STANDING;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState.is(this) || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean fog = Murk.at(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 0;
        Murk.clear(serverLevel, pos, MurkConfig.lanternRadius(), Murk.Clearing.LANTERN);
        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.7F, 1.6F);
        if (fog) {
            // The fog that was here leaves in every direction.
            serverLevel.sendParticles(MurkBlocks.WISP.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    WISPS, 0.4, 0.3, 0.4, 0.35);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!newState.is(this) && level instanceof ServerLevel serverLevel) {
            Murk.restore(serverLevel, pos);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.5F, 1.4F);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            double angle = random.nextDouble() * Math.PI * 2;
            level.addParticle(MurkBlocks.GOLD.get(), pos.getX() + 0.5 + 0.55 * Math.cos(angle),
                    pos.getY() + 0.2 + 0.6 * random.nextDouble(), pos.getZ() + 0.5 + 0.55 * Math.sin(angle),
                    0, 0.01, 0);
        }
    }
}
