package dev.doomforge.ruin.foundry;

import com.mojang.serialization.MapCodec;
import dev.doomforge.ruin.foundry.core.DoorShape;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One block of the great door. It is only in the way: {@link FoundryDoorEntity} decides and draws. It faces whoever comes. */
public class FoundryDoorBlock extends HorizontalDirectionalBlock {
    /** To the clockwise side of where it faces. */
    public static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, DoorShape.WIDTH - 1);
    public static final IntegerProperty ROW = IntegerProperty.create("row", 0, DoorShape.HEIGHT - 1);
    /** The door has gone up past it. */
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    private static final MapCodec<FoundryDoorBlock> CODEC = simpleCodec(FoundryDoorBlock::new);
    private static final VoxelShape ALONG_X = box(0, 0, 4, 16, 16, 12);
    private static final VoxelShape ALONG_Z = box(4, 0, 0, 12, 16, 16);

    public FoundryDoorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COLUMN, DoorShape.WIDTH / 2)
                .setValue(ROW, DoorShape.HEIGHT - 1).setValue(OPEN, false));
    }

    /** Where its middle and top block is. */
    static BlockPos heart(BlockState state, BlockPos pos) {
        return pos.relative(state.getValue(FACING).getClockWise(), DoorShape.WIDTH / 2 - state.getValue(COLUMN))
                .above(DoorShape.HEIGHT - 1 - state.getValue(ROW));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLUMN, ROW, OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(OPEN);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(heart(state, pos)) instanceof FoundryDoorEntity heart) {
            heart.touched(server, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
