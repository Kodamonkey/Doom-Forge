package dev.doomforge.ruin;

import dev.doomforge.ruin.net.StelePayload;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;

/** A standing stone with a few words of those who made the forges. The words are in the lower half. */
public final class SteleBlock extends TallStoneBlock implements EntityBlock {
    private static final VoxelShape LOWER_X = Shapes.or(box(3, 0, 0, 13, 3, 16), box(5, 3, 1.5, 11, 16, 14.5));
    private static final VoxelShape LOWER_Z = Shapes.or(box(0, 0, 3, 16, 3, 13), box(1.5, 3, 5, 14.5, 16, 11));
    private static final VoxelShape UPPER_X = box(5, 0, 1.5, 11, 14, 14.5);
    private static final VoxelShape UPPER_Z = box(1.5, 0, 5, 14.5, 14, 11);

    public SteleBlock(Properties properties) {
        super(properties, SteleBlock::new);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean alongX = state.getValue(FACING).getAxis() == Direction.Axis.X;
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? alongX ? LOWER_X : LOWER_Z : alongX ? UPPER_X : UPPER_Z;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new SteleEntity(pos, state) : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(foot(state, pos)) instanceof SteleEntity stele) {
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.7F, 0.5F);
            PacketDistributor.sendToPlayer(serverPlayer, new StelePayload(stele.text()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
