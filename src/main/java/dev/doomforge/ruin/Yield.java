package dev.doomforge.ruin;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * A set of structures that comes first where two want the same ground, and up to how many chunks away it is looked
 * for. Two that yielded to each other would ask for ever.
 */
public record Yield(ResourceKey<StructureSet> set, int chunks) {
    public static final Codec<Yield> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.STRUCTURE_SET).fieldOf("set").forGetter(Yield::set),
            ExtraCodecs.intRange(1, 16).fieldOf("chunks").forGetter(Yield::chunks)
    ).apply(i, Yield::new));

    /** @param there whether that structure, in that chunk, is in the way */
    static boolean toAny(List<Yield> yields, GenerationContext context, BiPredicate<Structure, ChunkPos> there) {
        if (yields.isEmpty()) {
            return false;
        }
        Registry<StructureSet> sets = context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        return yields.stream().anyMatch(y -> {
            StructureSet set = sets.get(y.set);
            return set != null && set.placement() instanceof RandomSpreadStructurePlacement spread
                    && near(spread, context.seed(), context.chunkPos(), y.chunks).stream().anyMatch(chunk ->
                            set.structures().stream().anyMatch(entry -> there.test(entry.structure().value(), chunk)));
        });
    }

    /** Asks each of them whether it will be built there. Milliseconds, so only for a place that is good otherwise. */
    public static boolean toAny(List<Yield> yields, GenerationContext context) {
        return toAny(yields, context, (structure, chunk) -> structure.findValidGenerationPoint(
                new GenerationContext(context.registryAccess(), context.chunkGenerator(), context.biomeSource(),
                        context.randomState(), context.structureTemplateManager(), context.seed(), chunk,
                        context.heightAccessor(), structure.biomes()::contains)).isPresent());
    }

    /** The chunks no farther than this where one of those may be. */
    private static Set<ChunkPos> near(RandomSpreadStructurePlacement spread, long seed, ChunkPos chunk, int chunks) {
        Set<ChunkPos> found = new HashSet<>();
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                ChunkPos other = spread.getPotentialStructureChunk(seed, chunk.x + i * chunks, chunk.z + j * chunks);
                if (other.getChessboardDistance(chunk) <= chunks
                        && spread.applyAdditionalChunkRestrictions(other.x, other.z, seed)) {
                    found.add(other);
                }
            }
        }
        return found;
    }

    /** The quick answer for those that stay in their chunk: whether the land there is of the kind they are found in. */
    static boolean suits(GenerationContext context, Structure structure, ChunkPos chunk) {
        BlockPos middle = chunk.getMiddleBlockPosition(0);
        int height = new RoughGround(context.randomState()).height(middle.getX(), middle.getZ());
        return structure.biomes().contains(biome(context, middle.atY(height)));
    }

    static Holder<Biome> biome(GenerationContext context, BlockPos pos) {
        return context.biomeSource().getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2,
                context.randomState().sampler());
    }
}
