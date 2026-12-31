package dev.doomforge.ruin;

import dev.doomforge.murk.MurkBlocks;
import dev.doomforge.progress.ForgeBlock;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.rival.Arena;
import dev.doomforge.ruin.core.Canvas;
import dev.doomforge.ruin.core.Cell;
import dev.doomforge.ruin.core.Mark;
import dev.doomforge.ruin.core.Mat;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.RuinPlan;
import dev.doomforge.ruin.core.Spot;
import dev.doomforge.ruin.core.Stage;
import java.lang.ref.SoftReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.neoforged.neoforge.common.world.PieceBeardifierModifier;

/**
 * A whole ruin in one piece: only its seed is saved, and each chunk draws it again and builds the columns that are
 * its own. The land is levelled around its middle, not under all of its drawing.
 */
public final class RuinPiece extends StructurePiece implements PieceBeardifierModifier {
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** How far down it looks for firm ground to stand on. */
    private static final int ROOTS = 24;
    /** How much of it there is at least. */
    private static final int THICK = 6;
    /** How far from its floor the ground around it may be and still get its ash and its rubble. */
    private static final int AROUND = 10;

    private final RuinKind kind;
    private final long seed;
    private final int quarters;
    /** The cell in the middle, right above the floor. */
    private final BlockPos middle;
    /** Several threads may build different chunks; at worst it is drawn twice. */
    private volatile SoftReference<RuinPlan> drawn = new SoftReference<>(null);

    public RuinPiece(RuinKind kind, long seed, int quarters, BlockPos middle) {
        super(RuinRegistry.RUIN_PIECE.get(), 0, new BoundingBox(middle.getX() - kind.reach(), middle.getY() + kind.low(),
                middle.getZ() - kind.reach(), middle.getX() + kind.reach(), middle.getY() + kind.high(),
                middle.getZ() + kind.reach()));
        this.kind = kind;
        this.seed = seed;
        this.quarters = quarters;
        this.middle = middle.immutable();
    }

    public RuinPiece(CompoundTag tag) {
        super(RuinRegistry.RUIN_PIECE.get(), tag);
        kind = RuinKind.valueOf(tag.getString("kind"));
        seed = tag.getLong("seed");
        quarters = tag.getInt("quarters");
        middle = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("kind", kind.name());
        tag.putLong("seed", seed);
        tag.putInt("quarters", quarters);
        tag.putInt("x", middle.getX());
        tag.putInt("y", middle.getY());
        tag.putInt("z", middle.getZ());
    }

    @Override
    public BoundingBox getBeardifierBox() {
        int base = kind.base();
        return new BoundingBox(middle.getX() - base, middle.getY(), middle.getZ() - base, middle.getX() + base,
                middle.getY() + kind.high(), middle.getZ() + base);
    }

    @Override
    public TerrainAdjustment getTerrainAdjustment() {
        return TerrainAdjustment.BEARD_THIN;
    }

    @Override
    public int getGroundLevelDelta() {
        return 0;
    }

    public RuinKind kind() {
        return kind;
    }

    /** Of its drawing. */
    public long seed() {
        return seed;
    }

    /** How far that is turned. */
    public int quarters() {
        return quarters;
    }

    /** The cell in the middle, right above the floor. */
    public BlockPos middle() {
        return middle;
    }

    public RuinPlan plan() {
        RuinPlan plan = drawn.get();
        if (plan == null) {
            plan = RuinPlan.draw(kind, seed, quarters);
            drawn = new SoftReference<>(plan);
        }
        return plan;
    }

    /** Where a cell of the drawing is in the world. */
    public BlockPos at(Spot spot) {
        return middle.offset(spot.x(), spot.y(), spot.z());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        RuinPlan plan = plan();
        List<BlockPos> joined = new ArrayList<>();
        int reach = kind.reach();
        for (int x = Math.max(box.minX(), middle.getX() - reach); x <= Math.min(box.maxX(), middle.getX() + reach); x++) {
            for (int z = Math.max(box.minZ(), middle.getZ() - reach); z <= Math.min(box.maxZ(), middle.getZ() + reach); z++) {
                column(level, plan.canvas(), x - middle.getX(), z - middle.getZ(), joined);
            }
        }
        for (Mark mark : plan.marks()) {
            BlockPos at = middle.offset(mark.x(), mark.y(), mark.z());
            if (box.isInside(at)) {
                furnish(level, plan, mark, at, random);
            }
        }
        join(level, joined);
    }

    private void column(WorldGenLevel level, Canvas canvas, int dx, int dz, List<BlockPos> joined) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(middle.getX() + dx, 0, middle.getZ() + dz);
        int top = top(level, pos);
        BlockState surface = level.getBlockState(pos.setY(top));
        BlockState under = level.getBlockState(pos.setY(top - 2));
        if (!firm(level, pos.setY(top))) {
            surface = Blocks.GRASS_BLOCK.defaultBlockState();
        }
        if (!firm(level, pos.setY(top - 2))) {
            under = Blocks.DIRT.defaultBlockState();
        }
        boolean floored = canvas.floored(dx, dz);
        int lowest = Integer.MAX_VALUE;
        for (int y = canvas.high(); y >= canvas.low(); y--) {
            int cell = canvas.get(dx, y, dz);
            pos.setY(middle.getY() + y);
            if (cell == Cell.NOTHING) {
                // Over a floor there is only what is drawn: no hillside comes in.
                if (floored && y >= 0 && !level.isEmptyBlock(pos)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
                }
                continue;
            }
            Mat mat = Cell.mat(cell);
            level.setBlock(pos, RuinBlocks.of(cell, canvas.mat(dx, y + 1, dz).solid() ? under : surface), QUIET);
            if (RuinBlocks.joins(mat)) {
                joined.add(pos.immutable());
            }
            if (mat.solid()) {
                lowest = y;
            }
        }
        if (floored) {
            roots(level, pos.setY(middle.getY() + lowest - 1));
        } else {
            if (beside(canvas, dx, dz)) {
                top = dam(level, pos.setY(top + 1), surface);
            }
            if (Math.abs(top + 1 - middle.getY()) <= AROUND) {
                around(level, canvas, dx, dz, pos.setY(top), joined);
            }
        }
    }

    /** It touches the floor, or a bowl one block deeper. */
    private static boolean beside(Canvas canvas, int dx, int dz) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int x = dx + side.getStepX();
            int z = dz + side.getStepZ();
            if (canvas.mat(x, -1, z).solid() || canvas.mat(x, -2, z).solid()) {
                return true;
            }
        }
        return false;
    }

    /** A pool that touches a ruin would pour into it: its shore goes up to its surface. Says where the ground is now. */
    private static int dam(WorldGenLevel level, BlockPos.MutableBlockPos pos, BlockState soil) {
        while (!level.getFluidState(pos).isEmpty()) {
            level.setBlock(pos, soil, QUIET);
            pos.move(0, 1, 0);
        }
        return pos.getY() - 1;
    }

    /** The topmost block of the ground in this column, looking down from well above the floor. */
    private int top(WorldGenLevel level, BlockPos.MutableBlockPos pos) {
        int y = middle.getY() + ROOTS;
        while (y > middle.getY() - ROOTS && !firm(level, pos.setY(y))) {
            y--;
        }
        return y;
    }

    private static boolean firm(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isCollisionShapeFullBlock(level, pos) && !state.is(BlockTags.LEAVES)
                && !state.is(BlockTags.LOGS);
    }

    /** Fills down to firm ground, and through the thin roof of a cave: nothing hangs over a slope or a hole. */
    private static void roots(WorldGenLevel level, BlockPos.MutableBlockPos pos) {
        for (int i = 0; i < ROOTS && (i < THICK || !firm(level, pos)); i++) {
            if (!firm(level, pos)) {
                level.setBlock(pos, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), QUIET);
            }
            pos.move(0, -1, 0);
        }
    }

    /** Outside of its floor the ground keeps its shape, with ash and rubble on it. */
    private static void around(WorldGenLevel level, Canvas canvas, int dx, int dz, BlockPos.MutableBlockPos top,
            List<BlockPos> joined) {
        if (!firm(level, top) || !level.getFluidState(top.above()).isEmpty()) {
            return;
        }
        BlockState soil = level.getBlockState(top);
        int ground = canvas.ground(dx, dz);
        if (ground != Cell.NOTHING) {
            level.setBlock(top, RuinBlocks.of(ground, soil), QUIET);
        }
        int fallen = canvas.fallen(dx, dz);
        if (fallen != Cell.NOTHING && canvas.get(dx, 0, dz) == Cell.NOTHING) {
            top.move(0, 1, 0);
            level.setBlock(top, RuinBlocks.of(fallen, soil), QUIET);
            if (RuinBlocks.joins(Cell.mat(fallen))) {
                joined.add(top.immutable());
            }
        }
    }

    private void furnish(WorldGenLevel level, RuinPlan plan, Mark mark, BlockPos at, RandomSource random) {
        switch (mark.kind()) {
            case FORGE -> level.setBlock(at, ProgressRegistry.FORGE.get().defaultBlockState().setValue(ForgeBlock.LIT, false), QUIET);
            case HEART -> level.setBlock(at, MurkBlocks.MURK_HEART.get().defaultBlockState(), QUIET);
            case CHEST -> {
                level.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, RuinBlocks.side(mark.side())), QUIET);
                RandomizableContainer.setBlockEntityLootTable(level, random, at,
                        ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(mark.text())));
            }
            case STELE -> Steles.place(level, at, RuinBlocks.side(mark.side()), mark.text());
            case KNIGHT, BROKEN_KNIGHT -> TallStoneBlock.put(level, at, RuinRegistry.STONE_KNIGHT.get().defaultBlockState()
                    .setValue(TallStoneBlock.FACING, RuinBlocks.side(mark.side()))
                    .setValue(StoneKnightBlock.BROKEN, mark.kind() == Mark.Kind.BROKEN_KNIGHT));
            case TRAP -> EmberTraps.place(level, at, mark.trap(),
                    mark.boss() ? plan.stage().map(s -> arena(at, s)).orElse(null) : null);
        }
    }

    private Arena arena(BlockPos trap, Stage stage) {
        return new Arena(trap, at(stage.centre()), stage.radius(), at(stage.entrance()),
                stage.pillars().stream().map(this::at).toList());
    }

    /** Walls, bars and stairs take their shape when their neighbours are there: in new land, once all of it is built. */
    private static void join(WorldGenLevel level, List<BlockPos> joined) {
        for (BlockPos pos : joined) {
            ChunkAccess chunk = level.getChunk(pos);
            if (chunk instanceof ProtoChunk) {
                chunk.markPosForPostprocessing(pos);
            } else {
                BlockState state = level.getBlockState(pos);
                level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), QUIET);
            }
        }
    }
}
