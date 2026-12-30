package dev.doomforge.ruin.foundry;

import com.mojang.serialization.MapCodec;
import dev.doomforge.ruin.Fires;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Fire behind bars. Those of a room with a crucible stay cold until it burns. */
public final class LampBlock extends Block implements Fires.Flame {
    public static final BooleanProperty LIT = Fires.LIT;
    private static final MapCodec<LampBlock> CODEC = simpleCodec(LampBlock::new);

    public LampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(Fires.PLACED, false));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(Fires.PLACED, true);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Fires.comesBack(state, level, pos);
    }

    @Override
    protected MapCodec<LampBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, Fires.PLACED);
    }
}
