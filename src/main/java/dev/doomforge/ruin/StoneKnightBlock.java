package dev.doomforge.ruin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One of those who swore with Oren: a knight of stone leaning on his sword. Some have lost their head. */
public final class StoneKnightBlock extends TallStoneBlock {
    public static final BooleanProperty BROKEN = BooleanProperty.create("broken");
    private static final VoxelShape LOWER = Shapes.or(box(1, 0, 1, 15, 4, 15), box(3, 4, 3, 13, 16, 13));
    private static final VoxelShape UPPER = box(2, 0, 3, 14, 15, 13);
    private static final VoxelShape STUMP = box(2, 0, 3, 14, 7, 13);

    public StoneKnightBlock(Properties properties) {
        super(properties, StoneKnightBlock::new);
        registerDefaultState(defaultBlockState().setValue(BROKEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BROKEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER : state.getValue(BROKEN) ? STUMP : UPPER;
    }
}
