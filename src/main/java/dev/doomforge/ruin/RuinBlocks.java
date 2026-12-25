package dev.doomforge.ruin;

import dev.doomforge.ruin.core.Cell;
import dev.doomforge.ruin.core.Mat;
import dev.doomforge.ruin.foundry.FoundryBlocks;
import dev.doomforge.ruin.foundry.LampBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** The block for each cell of a drawing. */
final class RuinBlocks {
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    private RuinBlocks() {
    }

    static Direction side(int side) {
        return SIDES[side & 3];
    }

    /** @param soil what the ground is made of there */
    static BlockState of(int cell, BlockState soil) {
        Direction side = side(Cell.side(cell));
        boolean flag = Cell.flag(cell);
        return switch (Cell.mat(cell)) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case SOIL -> soil;
            case EARTH -> soil.is(Blocks.DIRT) || !soil.is(BlockTags.DIRT) ? soil : Blocks.SOUL_SOIL.defaultBlockState();
            case BRICK -> Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            case CRACKED -> Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
            case ROUGH -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            case TILE -> Blocks.DEEPSLATE_TILES.defaultBlockState();
            case TILE_CRACKED -> Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState();
            case POLISHED -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            case CHISELED -> Blocks.CHISELED_DEEPSLATE.defaultBlockState();
            case IRON -> RuinRegistry.DARK_IRON.get().defaultBlockState();
            case RUNE -> RuinRegistry.EMBER_RUNES.get().defaultBlockState();
            case GREEN_RUNE -> RuinRegistry.VEILED_RUNES.get().defaultBlockState();
            case FIRE -> FoundryBlocks.LAMP.get().defaultBlockState().setValue(LampBlock.LIT, true);
            case PILLAR -> lying(Blocks.POLISHED_BASALT, side, flag);
            case GRAVEL -> Blocks.GRAVEL.defaultBlockState();
            case COAL -> Blocks.COAL_BLOCK.defaultBlockState();
            case ASH -> RuinRegistry.ASH_BLOCK.get().defaultBlockState();
            case ROOT -> lying(RuinRegistry.ASH_ROOT.get(), side, flag);
            case BARREL -> Blocks.BARREL.defaultBlockState();
            case STAIR -> stair(Blocks.DEEPSLATE_BRICK_STAIRS, side, flag);
            case TILE_STAIR -> stair(Blocks.DEEPSLATE_TILE_STAIRS, side, flag);
            case ROUGH_STAIR -> stair(Blocks.COBBLED_DEEPSLATE_STAIRS, side, flag);
            case SLAB -> slab(Blocks.DEEPSLATE_BRICK_SLAB, flag);
            case TILE_SLAB -> slab(Blocks.DEEPSLATE_TILE_SLAB, flag);
            case ROUGH_SLAB -> slab(Blocks.COBBLED_DEEPSLATE_SLAB, flag);
            case WALL -> Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
            case BARS -> Blocks.IRON_BARS.defaultBlockState();
            case CHAIN -> lying(Blocks.CHAIN, side, flag);
            case ANVIL -> Blocks.DAMAGED_ANVIL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side);
            case CAULDRON -> Blocks.CAULDRON.defaultBlockState();
            case BRAZIER -> RuinRegistry.BRAZIER.get().defaultBlockState();
            case GRINDSTONE -> Blocks.GRINDSTONE.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side)
                    .setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR);
            case VEIL -> RuinRegistry.ASH_VEIL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side)
                    .setValue(AshVeilBlock.END, flag);
        };
    }

    /** Whether how it looks depends on what is next to it. */
    static boolean joins(Mat mat) {
        return switch (mat) {
            case WALL, BARS, STAIR, TILE_STAIR, ROUGH_STAIR -> true;
            default -> false;
        };
    }

    private static BlockState lying(Block block, Direction side, boolean upright) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, upright ? Direction.Axis.Y : side.getAxis());
    }

    private static BlockState stair(Block block, Direction side, boolean over) {
        return block.defaultBlockState().setValue(StairBlock.FACING, side).setValue(StairBlock.HALF, over ? Half.TOP : Half.BOTTOM);
    }

    private static BlockState slab(Block block, boolean top) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }
}
