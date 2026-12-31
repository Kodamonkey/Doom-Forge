package dev.doomforge.rival;

import dev.doomforge.DoomForge;
import dev.doomforge.place.core.BridgeSite;
import dev.doomforge.place.core.BridgeSite.Cell;
import dev.doomforge.place.core.BridgeSite.Land;
import dev.doomforge.place.core.BridgeSite.Piece;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** A {@link BridgeSite} in blocks: what it finds in the land, and what it puts there. It never loads a chunk. */
public final class BridgeBuilder implements Land {
    /** {@code data/doomforge/tags/block/bridge_ground.json}: what nobody has to have put there. */
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "bridge_ground"));
    /** The players see it, and no block around hears of it: whatever is there stays as it was. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;
    @Nullable
    private LevelChunk chunk;

    public BridgeBuilder(ServerLevel level) {
        this.level = level;
    }

    @Nullable
    private LevelChunk chunk(int x, int z) {
        ChunkPos at = new ChunkPos(x >> 4, z >> 4);
        if (chunk == null || !chunk.getPos().equals(at)) {
            chunk = level.getChunkSource().getChunkNow(at.x, at.z);
        }
        return chunk;
    }

    @Override
    public boolean loaded(int x, int z) {
        return chunk(x, z) != null && level.getWorldBorder().isWithinBounds(x, z);
    }

    @Override
    public int top(int x, int z) {
        LevelChunk here = chunk(x, z);
        return here == null ? level.getMinBuildHeight() : here.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x & 15, z & 15) + 1;
    }

    @Override
    public Cell at(int x, int y, int z) {
        LevelChunk here = chunk(x, z);
        if (here == null || level.isOutsideBuildHeight(y)) {
            return Cell.BUILT;
        }
        BlockState state = here.getBlockState(new BlockPos(x, y, z));
        if (state.isAir()) {
            return Cell.FREE;
        }
        if (state.is(GROUND)) {
            return Cell.NATURAL;
        }
        // Somebody lights a fire, and a light or an empty block of a structure is put there by hand.
        if (!state.is(BlockTags.REPLACEABLE) || state.is(BlockTags.FIRE) || state.is(Blocks.LIGHT) || state.is(Blocks.STRUCTURE_VOID)) {
            return Cell.BUILT;
        }
        if (state.getFluidState().isEmpty()) {
            return Cell.FREE;
        }
        return state.getFluidState().is(FluidTags.WATER) ? Cell.WATER : Cell.BUILT;
    }

    /** All of it or nothing: whether every piece still had where to go. */
    public boolean build(BridgeSite site) {
        for (Piece piece : site.pieces()) {
            Cell now = at(piece.x(), piece.y(), piece.z());
            if (now != Cell.FREE && now != Cell.WATER) {
                return false;
            }
        }
        for (Piece piece : site.pieces()) {
            BlockPos at = new BlockPos(piece.x(), piece.y(), piece.z());
            uproot(at);
            level.setBlock(at, block(site, piece), QUIETLY);
        }
        return true;
    }

    /** The other half of a tall plant that a piece takes the place of. */
    private void uproot(BlockPos at) {
        BlockState plant = level.getBlockState(at);
        if (plant.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            BlockPos other = plant.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? at.above() : at.below();
            BlockState half = level.getBlockState(other);
            if (half.is(plant.getBlock())) {
                level.setBlock(other, half.getFluidState().createLegacyBlock(), QUIETLY);
            }
        }
    }

    private static BlockState block(BridgeSite site, Piece piece) {
        Direction ahead = site.alongX() ? Direction.EAST : Direction.SOUTH;
        Direction aside = site.alongX() ? Direction.SOUTH : Direction.EAST;
        BlockState state = switch (piece.kind()) {
            case DECK -> Blocks.SPRUCE_PLANKS.defaultBlockState();
            case STEP -> Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, piece.way() > 0 ? ahead : ahead.getOpposite());
            case FILL -> Blocks.STONE_BRICKS.defaultBlockState();
            case PILLAR, POST -> Blocks.STONE_BRICK_WALL.defaultBlockState();
            case LANTERN -> Blocks.LANTERN.defaultBlockState();
            case TRIM -> Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true)
                    .setValue(TrapDoorBlock.FACING, piece.way() > 0 ? aside : aside.getOpposite());
        };
        return piece.wet() && state.hasProperty(BlockStateProperties.WATERLOGGED)
                ? state.setValue(BlockStateProperties.WATERLOGGED, true) : state;
    }
}
