package dev.doomforge.ruin.foundry;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The block of the great door that holds its {@link FoundryDoorEntity}. */
public final class FoundryDoorHeartBlock extends FoundryDoorBlock implements EntityBlock {
    private static final MapCodec<FoundryDoorHeartBlock> CODEC = simpleCodec(FoundryDoorHeartBlock::new);

    public FoundryDoorHeartBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FoundryDoorEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != FoundryBlocks.DOOR_ENTITY.get() ? null
                : (l, pos, s, entity) -> ((FoundryDoorEntity) entity).tick();
    }
}
