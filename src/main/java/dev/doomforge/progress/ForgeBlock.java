package dev.doomforge.progress;

import com.mojang.serialization.MapCodec;
import dev.doomforge.ruin.Fires;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** An old forge. Cold, it smokes to be found; lit, it is where a player rests, learns, tempers and travels from. */
public final class ForgeBlock extends BaseEntityBlock implements Fires.DeepEmber {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final MapCodec<ForgeBlock> CODEC = simpleCodec(ForgeBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(2, 3, 2, 14, 5, 14),
            Block.box(5, 5, 5, 11, 9, 11), Block.box(1, 9, 1, 15, 14, 15), Block.box(0, 9, 0, 3, 16, 3),
            Block.box(13, 9, 0, 16, 16, 3), Block.box(0, 9, 13, 3, 16, 16), Block.box(13, 9, 13, 16, 16, 16));

    public ForgeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    public static boolean isLit(BlockState state) {
        return state.getBlock() instanceof ForgeBlock && state.getValue(LIT);
    }

    @Override
    protected MapCodec<ForgeBlock> codec() {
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            Forges.use(serverPlayer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel serverLevel && isLit(state) && !isLit(oldState)) {
            Forges.onLit(serverLevel, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && isLit(state) && !isLit(newState)) {
            Forges.onPutOut(serverLevel, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Lit, it flares up; cold, it only throws a spark: lighting it is for whoever rests there. */
    @Override
    public void stirred(ServerLevel level, BlockPos pos, BlockState state) {
        boolean lit = isLit(state);
        level.sendParticles(ProgressRegistry.EMBER.get(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, lit ? 40 : 4,
                0.25, 0.2, 0.25, lit ? 0.12 : 0.03);
        level.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, lit ? 0.6F : 0.2F, lit ? 0.7F : 1.4F);
    }

    /** Asked by Minecraft when somebody whose last rest was here comes back from death. */
    @Override
    public Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState state, EntityType<?> type,
            LevelReader level, BlockPos pos, float orientation) {
        return isLit(state) ? Forges.standBeside(level, pos).map(at -> ServerPlayer.RespawnPosAngle.of(at, pos))
                : Optional.empty();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgeBlockEntity(pos, state);
    }

    /** Only the smoke, and only where it is seen: a lit forge has no work to do. */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide && !state.getValue(LIT)
                ? createTickerHelper(type, ProgressRegistry.FORGE_ENTITY.get(), ForgeBlockEntity::smoke) : null;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        for (int i = 0; i < 2; i++) {
            level.addParticle(ProgressRegistry.EMBER.get(), pos.getX() + 0.25 + random.nextDouble() * 0.5,
                    pos.getY() + 0.9 + random.nextDouble() * 0.5, pos.getZ() + 0.25 + random.nextDouble() * 0.5,
                    (random.nextDouble() - 0.5) * 0.03, 0.03 + random.nextDouble() * 0.04, (random.nextDouble() - 0.5) * 0.03);
        }
        if (random.nextInt(12) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE,
                    SoundSource.BLOCKS, 0.7F, 0.7F + random.nextFloat() * 0.3F, false);
        }
    }
}
