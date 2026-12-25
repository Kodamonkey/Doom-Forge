package dev.doomforge.ruin;

import dev.doomforge.ruin.core.RuinKind;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * How far the ruins are from where a player first appears, in worlds nobody has opened. It asks world generation
 * the same questions the game does, without making a single chunk. Hearts are left out: they need the fog of a world.
 */
public final class RuinSurvey {
    private static final int FARTHEST = 6000;

    /** @param distances from the spawn of each world to the nearest one, from less to more; {@link #FARTHEST} if none */
    public record Found(RuinKind kind, double[] distances, double sites) {
        public double worst() {
            return distances[distances.length - 1];
        }

        public double share(double within) {
            return Arrays.stream(distances).filter(d -> d <= within).count() / (double) distances.length;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%s: nearest median %.0f, p95 %.0f, worst %.0f; %.0f%% of its places are good",
                    kind, distances[distances.length / 2], distances[(int) (distances.length * 0.95)], worst(), sites * 100);
        }
    }

    private RuinSurvey() {
    }

    /** Worlds with seeds from 1 on, all of them with the land of the one that is open. */
    public static List<Found> of(MinecraftServer server, int seeds) {
        List<Found> found = new ArrayList<>();
        ServerLevel level = server.overworld();
        if (!(level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator)) {
            return found;
        }
        for (StructureSet set : server.registryAccess().registryOrThrow(Registries.STRUCTURE_SET)) {
            for (StructureSet.StructureSelectionEntry entry : set.structures()) {
                if (entry.structure().value() instanceof RuinStructure ruin && ruin.kind() != RuinKind.HEART_HOLLOW
                        && set.placement() instanceof RandomSpreadStructurePlacement spread) {
                    found.add(survey(level, generator, entry.structure(), ruin.kind(), spread, seeds));
                }
            }
        }
        return found;
    }

    private static Found survey(ServerLevel level, NoiseBasedChunkGenerator generator, Holder<Structure> structure,
            RuinKind kind, RandomSpreadStructurePlacement spread, int seeds) {
        double[][] each = IntStream.rangeClosed(1, seeds).parallel()
                .mapToObj(seed -> nearest(level, generator, structure.value(), spread, seed)).toArray(double[][]::new);
        double tried = Arrays.stream(each).mapToDouble(e -> e[1]).sum();
        double good = Arrays.stream(each).filter(e -> e[0] < FARTHEST).count();
        return new Found(kind, Arrays.stream(each).mapToDouble(e -> e[0]).sorted().toArray(), good / tried);
    }

    /** Distance to the nearest one, and how many places were looked at until it was found. */
    private static double[] nearest(ServerLevel level, NoiseBasedChunkGenerator generator, Structure structure,
            RandomSpreadStructurePlacement spread, long seed) {
        RandomState random = RandomState.create(generator.generatorSettings().value(),
                level.registryAccess().lookupOrThrow(Registries.NOISE), seed);
        ChunkPos spawn = new ChunkPos(random.sampler().findSpawnPosition());
        BlockPos from = spawn.getMiddleBlockPosition(0);
        List<ChunkPos> places = new ArrayList<>();
        int rings = FARTHEST / (spread.spacing() * 16) + 1;
        for (int i = -rings; i <= rings; i++) {
            for (int j = -rings; j <= rings; j++) {
                places.add(spread.getPotentialStructureChunk(seed, spawn.x + i * spread.spacing(), spawn.z + j * spread.spacing()));
            }
        }
        places.sort(Comparator.comparingDouble(p -> distance(from, p.getMiddleBlockPosition(0))));
        int tried = 0;
        for (ChunkPos place : places) {
            tried++;
            Optional<Structure.GenerationStub> stub = structure.findValidGenerationPoint(new Structure.GenerationContext(
                    level.registryAccess(), generator, generator.getBiomeSource(), random, level.getStructureManager(), seed,
                    place, level, structure.biomes()::contains));
            if (stub.isPresent()) {
                return new double[] {distance(from, stub.get().position()), tried};
            }
        }
        return new double[] {FARTHEST, tried};
    }

    private static double distance(BlockPos a, BlockPos b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }
}
