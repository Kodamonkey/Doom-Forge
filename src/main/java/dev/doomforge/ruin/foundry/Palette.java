package dev.doomforge.ruin.foundry;

import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.ruin.foundry.core.Cell;
import dev.doomforge.ruin.foundry.core.DoorShape;
import dev.doomforge.ruin.foundry.core.Mat;
import dev.doomforge.ruin.foundry.core.Side;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** From what a drawing says to the block it becomes. */
final class Palette {
    private static final Map<Mat, Block> KNOWN = new EnumMap<>(Mat.class);

    private Palette() {
    }

    static Direction direction(Side side) {
        return switch (side) {
            case NORTH -> Direction.NORTH;
            case EAST -> Direction.EAST;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
        };
    }

    private static synchronized Block block(Mat mat) {
        return KNOWN.computeIfAbsent(mat, m -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse(m.id)));
    }

    /** Not for {@link Mat#TRAP} nor {@link Mat#STELE}: other parts place those. */
    static BlockState of(Cell cell) {
        BlockState state = block(cell.mat()).defaultBlockState();
        Direction to = direction(cell.side());
        int data = cell.data();
        return switch (cell.mat()) {
            case BRICK_STAIRS, TILE_STAIRS, TUFF_STAIRS, WOOD_STAIRS ->
                    state.setValue(StairBlock.FACING, to).setValue(StairBlock.HALF, data == 1 ? Half.TOP : Half.BOTTOM);
            case BRICK_SLAB, TILE_SLAB, TUFF_SLAB, WOOD_SLAB ->
                    state.setValue(SlabBlock.TYPE, data == 1 ? SlabType.TOP : SlabType.BOTTOM);
            case BASALT_PILLAR, BEAM, HAY, CHAIN -> state.setValue(RotatedPillarBlock.AXIS, data == 1 ? to.getAxis() : Direction.Axis.Y);
            case LANTERN -> state.setValue(LanternBlock.HANGING, data == 1);
            case CANDLES -> state.setValue(CandleBlock.CANDLES, Math.clamp(data, 1, 4)).setValue(CandleBlock.LIT, true);
            case CAMPFIRE -> state.setValue(CampfireBlock.SIGNAL_FIRE, true);
            case BARREL -> state.setValue(BarrelBlock.FACING, Direction.UP);
            case ANVIL, FURNACE, LADDER, CHEST -> state.setValue(BlockStateProperties.HORIZONTAL_FACING, to);
            case SEALED -> state.setValue(PlateBlock.SEALED, true);
            case LAMP_COLD -> state.setValue(LampBlock.LIT, false);
            case FORGE -> ProgressRegistry.FORGE.get().defaultBlockState();
            case JET -> state.setValue(FireJetBlock.BEAT, data & 3)
                    .setValue(FireJetBlock.FACING, data >= Mat.JET_UP ? Direction.UP : to);
            case DOOR -> {
                int column = data % DoorShape.WIDTH;
                int row = data / DoorShape.WIDTH;
                boolean heart = column == DoorShape.WIDTH / 2 && row == DoorShape.HEIGHT - 1;
                yield (heart ? FoundryBlocks.DOOR_HEART : FoundryBlocks.DOOR).get().defaultBlockState()
                        .setValue(FoundryDoorBlock.FACING, to).setValue(FoundryDoorBlock.COLUMN, column)
                        .setValue(FoundryDoorBlock.ROW, row);
            }
            case TRAP, STELE -> Blocks.CAVE_AIR.defaultBlockState();
            default -> state;
        };
    }
}
