package dev.doomforge.place;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.place.core.Drawing;
import dev.doomforge.place.core.Part;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * Makes the ground of the held days: what is in the {@link Drawing}, and nothing else. Its name and its one field are
 * written in every world. Without it a world opens all the same, but has no held days: NeoForge leaves out what it cannot read.
 */
public final class DrawnGenerator extends ChunkGenerator {
    public static final MapCodec<DrawnGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("biome").forGetter(generator -> generator.biome)
    ).apply(i, i.stable(DrawnGenerator::new)));

    private final Holder<Biome> biome;

    public DrawnGenerator(Holder<Biome> biome) {
        super(new FixedBiomeSource(biome));
        this.biome = biome;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** On a thread of its own, as every generator: the drawing never changes. */
    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Drawing.chunk(chunk.getPos().getMinBlockX(), chunk.getPos().getMinBlockZ(), (x, y, z, part) -> {
            BlockState state = PlaceBlocks.state(part);
            chunk.setBlockState(pos.set(x, y, z), state, false);
            floor.update(x & 15, y, z & 15, state);
            surface.update(x & 15, y, z & 15, state);
        });
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        for (int y = Drawing.MIN_Y + Drawing.HEIGHT - 1; y >= Drawing.MIN_Y; y--) {
            Part part = Drawing.at(x, y, z);
            if (part != Part.AIR && type.isOpaque().test(PlaceBlocks.state(part))) {
                return y + 1;
            }
        }
        return level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] column = new BlockState[Drawing.HEIGHT];
        for (int up = 0; up < column.length; up++) {
            column[up] = PlaceBlocks.state(Drawing.at(x, Drawing.MIN_Y + up, z));
        }
        return new NoiseColumn(Drawing.MIN_Y, column);
    }

    // Nothing of what other mods put in every biome or on every ground.

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structures, RandomState random, long seed) {
        return ChunkGeneratorStructureState.createForFlat(random, seed, biomeSource, Stream.empty());
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures,
            ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
    }

    @Override
    public int getMinY() {
        return Drawing.MIN_Y;
    }

    @Override
    public int getGenDepth() {
        return Drawing.HEIGHT;
    }

    /** There is none. */
    @Override
    public int getSeaLevel() {
        return Drawing.MIN_Y;
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
    }
}
