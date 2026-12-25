package dev.doomforge.murk;

import com.mojang.serialization.MapCodec;
import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.core.HeartRite;
import dev.doomforge.progress.WorldSaves;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What the fog of a place comes from. Closed under a crust nothing breaks until its waves are beaten
 * ({@link MurkHeartEntity}); then anybody can break it, and the fog around never comes back.
 */
public final class MurkHeartBlock extends BaseEntityBlock {
    /** What it looks like, and with it whether it can be broken. */
    public enum Look implements StringRepresentable {
        SEALED(5), AWAKE(9), OPEN(13);

        private final int light;

        Look(int light) {
            this.light = light;
        }

        int light() {
            return light;
        }

        static Look of(HeartRite.Phase phase) {
            return switch (phase) {
                case SEALED -> SEALED;
                case RISING, FIGHT -> AWAKE;
                case OPEN -> OPEN;
            };
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
    private static final MapCodec<MurkHeartBlock> CODEC = simpleCodec(MurkHeartBlock::new);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 15, 15);
    private static final int EXPERIENCE = 30;

    public MurkHeartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOOK, Look.SEALED));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOOK);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MurkHeartEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, MurkBlocks.HEART_ENTITY.get(), MurkHeartEntity::serverTick);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(LOOK) == Look.OPEN ? super.getDestroyProgress(state, player, level, pos) : 0;
    }

    /** Whoever hits it too soon is told why nothing happens. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide() && state.getValue(LOOK) != Look.OPEN) {
            level.playSound(null, pos, SoundEvents.SCULK_CATALYST_HIT, SoundSource.BLOCKS, 1, 0.5F);
            player.displayClientMessage(Component.translatable(state.getValue(LOOK) == Look.AWAKE
                    ? "message.doomforge.murk_heart.guarded" : "message.doomforge.murk_heart.sealed"), true);
        }
    }

    /** On the server, just before it goes. Not for explosions, which cannot break it, nor for commands. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockState gone = super.playerWillDestroy(level, pos, state, player);
        if (state.getValue(LOOK) == Look.OPEN && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof MurkHeartEntity heart) {
            Murk.clear(serverLevel, pos, MurkConfig.heartRadius(), Murk.Clearing.HEART);
            heart.reward(serverLevel, player);
            WorldSaves.soon(serverLevel.getServer());
        }
        return gone;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!newState.is(this) && level.getBlockEntity(pos) instanceof MurkHeartEntity heart) {
            heart.abandon();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, @Nullable BlockEntity blockEntity,
            @Nullable Entity breaker, ItemStack tool) {
        return state.getValue(LOOK) == Look.OPEN ? EXPERIENCE : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int flakes = state.getValue(LOOK) == Look.SEALED ? 1 : 3;
        for (int i = 0; i < flakes; i++) {
            level.addParticle(MurkBlocks.ASH.get(), pos.getX() - 0.3 + 1.6 * random.nextDouble(),
                    pos.getY() + 0.2 + random.nextDouble(), pos.getZ() - 0.3 + 1.6 * random.nextDouble(), 0, 0.05, 0);
        }
    }
}
