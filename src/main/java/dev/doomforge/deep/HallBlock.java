package dev.doomforge.deep;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Black iron of the Deep Forge. {@link #HEAT} is only seen on its channels and its fire. */
public class HallBlock extends Block {
    public static final int COLD = 0;
    public static final int RUNNING = 1;
    public static final int WARNING = 2;
    public static final int BURNING = 3;
    public static final IntegerProperty HEAT = IntegerProperty.create("heat", COLD, BURNING);

    public HallBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HEAT, COLD));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEAT);
    }

    static int light(BlockState state, int... byHeat) {
        return byHeat[state.getValue(HEAT)];
    }
}
