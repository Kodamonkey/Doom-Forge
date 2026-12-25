package dev.doomforge.ruin.foundry;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One of the two fires that open the great door. Whoever touches it lights it, and it never goes out. */
public final class CrucibleBlock extends BaseEntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final MapCodec<CrucibleBlock> CODEC = simpleCodec(CrucibleBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(box(3, 0, 3, 13, 3, 13), box(1, 3, 1, 15, 13, 15), box(0, 13, 0, 16, 16, 16));

    public CrucibleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected MapCodec<CrucibleBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrucibleEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof CrucibleEntity crucible) {
            if (state.getValue(LIT)) {
                player.displayClientMessage(Component.translatable("message.doomforge.crucible.burning"), true);
            } else {
                crucible.light(server);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof CrucibleEntity crucible) {
            crucible.spread(level);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        if (!state.getValue(LIT)) {
            // Something is still warm in there: it asks to be touched.
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.0, z, 0, 0.04, 0);
            }
            return;
        }
        for (int i = 0; i < 5; i++) {
            double a = random.nextGaussian() * 0.2;
            double b = random.nextGaussian() * 0.2;
            level.addParticle(ParticleTypes.FLAME, x + a, pos.getY() + 1.0 + random.nextDouble() * 0.4, z + b,
                    -a * 0.05, 0.04 + random.nextDouble() * 0.05, -b * 0.05);
        }
        level.addParticle(ParticleTypes.LAVA, x, pos.getY() + 1.1, z, 0, 0, 0);
        if (random.nextInt(8) == 0) {
            level.playLocalSound(x, pos.getY() + 1, z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1, 0.6F, false);
        }
    }
}
