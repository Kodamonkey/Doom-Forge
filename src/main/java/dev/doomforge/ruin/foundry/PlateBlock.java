package dev.doomforge.ruin.foundry;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;

/** Riveted iron. Sealed, around the hall of a guardian who still lives, nothing breaks it. */
public final class PlateBlock extends Block {
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");
    private static final MapCodec<PlateBlock> CODEC = simpleCodec(PlateBlock::new);

    public PlateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SEALED, false));
    }

    @Override
    protected MapCodec<PlateBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SEALED);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(SEALED) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getValue(SEALED) ? 3600000.0F : super.getExplosionResistance(state, level, pos, explosion);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return !state.getValue(SEALED) && super.canEntityDestroy(state, level, pos, entity);
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return state.getValue(SEALED) ? PushReaction.BLOCK : super.getPistonPushReaction(state);
    }

    /** Whoever digs is told why nothing happens. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide() && state.getValue(SEALED) && !player.isCreative()) {
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 1.6F);
            player.displayClientMessage(Component.translatable("message.doomforge.foundry_plate.sealed"), true);
        }
    }
}
