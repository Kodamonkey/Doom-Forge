package dev.doomforge.deep;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** The fire of the great mouth. Its picture is four blocks wide and four high: each block shows a piece of it. */
public final class HallFireBlock extends HallBlock {
    private static final int SIZE = 4;
    private static final IntegerProperty X = IntegerProperty.create("x", 0, SIZE - 1);
    private static final IntegerProperty Y = IntegerProperty.create("y", 0, SIZE - 1);

    public HallFireBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(X, Y);
    }

    BlockState piece(int x, int y) {
        return defaultBlockState().setValue(X, Math.floorMod(x, SIZE)).setValue(Y, Math.floorMod(y, SIZE));
    }
}
