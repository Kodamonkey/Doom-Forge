package dev.doomforge.ruin;

import com.mojang.serialization.MapCodec;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.ruin.core.TrapClock;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Embers that somebody left burning. Whoever comes close and sees them wakes what sleeps in them
 * ({@link EmberTrapEntity}). A handful on the floor or, where it takes the place of the floor, a cracked slab.
 */
public final class EmberTrapBlock extends BaseEntityBlock {
    /** What it looks like. While its guardian is out the embers only glimmer. */
    public enum Look implements StringRepresentable {
        ARMED(3), WAKING(11), OUT(1), SPENT(0);

        private final int light;

        Look(int light) {
            this.light = light;
        }

        int light() {
            return light;
        }

        static Look of(TrapClock.Phase phase) {
            return switch (phase) {
                case ARMED -> ARMED;
                case RISING -> WAKING;
                case OUT -> OUT;
                case SPENT -> SPENT;
            };
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
    /** Whether it is part of the floor. */
    public static final BooleanProperty SUNK = BooleanProperty.create("sunk");
    private static final MapCodec<EmberTrapBlock> CODEC = simpleCodec(EmberTrapBlock::new);
    private static final VoxelShape HEAP = box(2, 0, 2, 14, 2, 14);
    private static final float SPENT_BREAKS_IN = 10;

    public EmberTrapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LOOK, Look.ARMED).setValue(SUNK, false));
    }

    @Override
    protected MapCodec<EmberTrapBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOOK, SUNK);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SUNK) ? Shapes.block() : HEAP;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SUNK) ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(SUNK) ? Shapes.block() : Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Nobody gets rid of a trap before it wakes; its ashes can be swept away. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(LOOK) == Look.SPENT ? 1 / SPENT_BREAKS_IN : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EmberTrapEntity(pos, state);
    }

    /** Spent, it has nothing left to do. */
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || state.getValue(LOOK) == Look.SPENT ? null
                : createTickerHelper(type, RuinRegistry.TRAP_ENTITY.get(), EmberTrapEntity::serverTick);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LOOK) == Look.ARMED && random.nextInt(3) == 0) {
            level.addParticle(ProgressRegistry.EMBER.get(), pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() + (state.getValue(SUNK) ? 1.05 : 0.1), pos.getZ() + 0.3 + random.nextDouble() * 0.4,
                    0, 0.01 + random.nextDouble() * 0.02, 0);
        }
    }
}
