package dev.doomforge.ruin;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.config.RuinConfig;
import dev.doomforge.murk.Murk;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.Site;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * One of the ruins that are a single drawing. It looks around its chunk for the flattest dry ground and gives up if
 * there is none, so no ruin hangs from a cliff or stands in the water.
 */
public final class RuinStructure extends Structure implements Standing {
    public static final MapCodec<RuinStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.stringResolver(RuinStructure::name, RuinStructure::named).fieldOf("ruin").forGetter(s -> s.kind),
            Yield.CODEC.listOf().optionalFieldOf("yields_to", List.of()).forGetter(s -> s.yields)
    ).apply(i, RuinStructure::new));

    /**
     * Blocks it may move from the middle of its chunk. With the 8 to the corner of the chunk, which is what the
     * searches give, a ruin is never farther than {@link #FARTHEST_SHIFT} + 8 from where they say, in each axis.
     */
    private static final int FARTHEST_SHIFT = 32;
    private static final int[][] SHIFTS = shifts();
    /** Steepness at which a ruin settles down. */
    private static final int FLAT = 2;
    private static final int POINTS = 13;
    /** Open ground between two ruins, at least. */
    private static final int BETWEEN = 24;
    /** How thick the fog has to be over a heart. */
    private static final double THICK = 0.7;

    private final RuinKind kind;
    private final List<Yield> yields;

    private RuinStructure(StructureSettings settings, RuinKind kind, List<Yield> yields) {
        super(settings);
        this.kind = kind;
        this.yields = yields;
    }

    private static int[][] shifts() {
        int[][] shifts = new int[1 + 3 * 8][];
        shifts[0] = new int[] {0, 0};
        for (int i = 0; i < 24; i++) {
            int far = FARTHEST_SHIFT * (i / 8 + 1) / 3;
            double angle = (i + i / 8 * 0.5) * Math.PI / 4;
            shifts[i + 1] = new int[] {(int) Math.round(far * Math.cos(angle)), (int) Math.round(far * Math.sin(angle))};
        }
        return shifts;
    }

    private static String name(RuinKind kind) {
        return kind.name().toLowerCase(Locale.ROOT);
    }

    /** Null, which the codec reports, if there is no such ruin. */
    private static RuinKind named(String name) {
        return Arrays.stream(RuinKind.values()).filter(k -> name(k).equals(name)).findFirst().orElse(null);
    }

    public RuinKind kind() {
        return kind;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        // The neighbours are asked last: each of them has to look at its own ground.
        return site(context, FLAT).flatMap(middle -> settle(context, middle)).filter(middle -> !taken(context, middle)).map(middle -> new GenerationStub(middle, pieces -> pieces.addPiece(new RuinPiece(kind,
                context.random().nextLong(), context.random().nextInt(4), middle))));
    }

    @Override
    public Optional<GenerationStub> findValidGenerationPoint(GenerationContext context) {
        return builds() ? whereItStands(context) : Optional.empty();
    }

    @Override
    public boolean builds() {
        return RuinConfig.structures();
    }

    @Override
    public Optional<GenerationStub> whereItStands(GenerationContext context) {
        return super.findValidGenerationPoint(context);
    }

    /** By another ruin if both would be too close, and by the rest wherever their land is. */
    private boolean taken(GenerationContext context, BlockPos middle) {
        return Yield.toAny(yields, context, (structure, chunk) -> structure instanceof RuinStructure ruin
                ? crowds(context, ruin, chunk, middle) : Yield.suits(context, structure, chunk));
    }

    private boolean crowds(GenerationContext context, RuinStructure ruin, ChunkPos chunk, BlockPos middle) {
        double apart = kind.reach() + ruin.kind.reach() + BETWEEN;
        return ruin.site(new GenerationContext(context.registryAccess(), context.chunkGenerator(), context.biomeSource(),
                context.randomState(), context.structureTemplateManager(), context.seed(), chunk,
                context.heightAccessor(), ruin.biomes()::contains), FLAT)
                .filter(other -> Math.hypot(other.getX() - middle.getX(), other.getZ() - middle.getZ()) < apart)
                .isPresent();
    }

    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(),
                context.randomState());
    }

    /** @param enough how flat it has to be not to look any further */
    private Optional<BlockPos> site(GenerationContext context, int enough) {
        RoughGround ground = new RoughGround(context.randomState());
        BlockPos best = null;
        int bestSteepness = kind.steepest() + 1;
        for (int[] shift : SHIFTS) {
            int x = context.chunkPos().getMiddleBlockX() + shift[0];
            int z = context.chunkPos().getMiddleBlockZ() + shift[1];
            Site site = look(context, ground::height, x, z, bestSteepness);
            if (site != null && allowed(context, new BlockPos(x, site.level(), z))) {
                best = new BlockPos(x, site.level(), z);
                bestSteepness = site.steepness();
                if (bestSteepness <= enough) {
                    break;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    /** The same place at its exact height, unless looking closer it is wet or too steep after all. */
    private Optional<BlockPos> settle(GenerationContext context, BlockPos rough) {
        Site site = look(context, (x, z) -> height(context, x, z), rough.getX(), rough.getZ(), kind.steepest() + 1);
        return Optional.ofNullable(site).map(s -> rough.atY(s.level()));
    }

    /** Null if it is wet or as steep as {@code limit}. */
    private Site look(GenerationContext context, IntBinaryOperator ground, int x, int z, int limit) {
        Site site = new Site(POINTS);
        for (int i = 0; i < POINTS; i++) {
            double far = i == 0 ? 0 : i < 5 ? kind.base() * 0.5 : kind.base();
            double angle = i < 5 ? i * Math.PI / 2 : i * Math.PI / 4;
            int height = ground.applyAsInt((int) Math.round(x + far * Math.cos(angle)), (int) Math.round(z + far * Math.sin(angle)));
            if (height < context.chunkGenerator().getSeaLevel()) {
                return null;
            }
            site.add(height);
            if (site.steepness() >= limit) {
                return null;
            }
        }
        return site;
    }

    private boolean allowed(GenerationContext context, BlockPos middle) {
        return context.validBiome().test(Yield.biome(context, middle)) && (kind != RuinKind.HEART_HOLLOW || inTheFog(middle));
    }

    /** Its rim too, and with room over it: a heart out in the open would be no danger. */
    private static boolean inTheFog(BlockPos middle) {
        for (int i = 0; i < 4; i++) {
            int x = middle.getX() + (i < 2 ? 10 : -10);
            int z = middle.getZ() + (i % 2 == 0 ? 10 : -10);
            if (Murk.born(x, middle.getY() + 3, z) < THICK) {
                return false;
            }
        }
        return true;
    }

    @Override
    public StructureType<?> type() {
        return RuinRegistry.RUIN.get();
    }
}
