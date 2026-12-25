package dev.doomforge.progress;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * Finds the nearest structure that is not one of those to skip. Minecraft's own search
 * ({@code ChunkGenerator.findNearestMapStructure}) cannot skip any but the ones it already gave once, and stops
 * at the first of a square ring, which may not be the nearest. Only for structures scattered with
 * {@code random_spread}, which are all of this mod's.
 */
public final class StructureSearch {
    /** How far from where a structure is found the forge in it may be, along each axis. */
    private static final int REACH = 64;

    private record Candidate(ChunkPos chunk, Holder<Structure> structure, StructurePlacement placement, double distance) {
    }

    private StructureSearch() {
    }

    /**
     * Skips those that have one of these places inside. Being near is not enough: two of them may have moved
     * towards each other.
     *
     * <p>Takes a moment the first time in an unexplored world, like {@code /locate}; Minecraft remembers the answers.
     */
    public static Optional<BlockPos> nearest(ServerLevel level, TagKey<Structure> tag, BlockPos from, int blocks,
            List<BlockPos> known) {
        Optional<HolderSet.Named<Structure>> wanted = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(tag);
        if (wanted.isEmpty()) {
            return Optional.empty();
        }
        List<Candidate> candidates = new ArrayList<>();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        for (Holder<Structure> structure : wanted.get()) {
            for (StructurePlacement placement : state.getPlacementsForStructure(structure)) {
                if (placement instanceof RandomSpreadStructurePlacement spread) {
                    addCandidates(candidates, structure, spread, state.getLevelSeed(), from, blocks);
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::distance));
        for (Candidate c : candidates) {
            BlockPos pos = c.placement.getLocatePos(c.chunk);
            if (present(level, c) && known.stream().noneMatch(k -> Math.abs(k.getX() - pos.getX()) <= REACH
                    && Math.abs(k.getZ() - pos.getZ()) <= REACH && start(level, c).getBoundingBox().isInside(k))) {
                return Optional.of(pos);
            }
        }
        return Optional.empty();
    }

    private static void addCandidates(List<Candidate> out, Holder<Structure> structure,
            RandomSpreadStructurePlacement spread, long seed, BlockPos from, int blocks) {
        int chunkX = SectionPos.blockToSectionCoord(from.getX());
        int chunkZ = SectionPos.blockToSectionCoord(from.getZ());
        int rings = blocks / (spread.spacing() * 16) + 1;
        for (int i = -rings; i <= rings; i++) {
            for (int j = -rings; j <= rings; j++) {
                ChunkPos chunk = spread.getPotentialStructureChunk(seed, chunkX + i * spread.spacing(),
                        chunkZ + j * spread.spacing());
                BlockPos pos = spread.getLocatePos(chunk);
                double distance = Math.hypot(pos.getX() - from.getX(), pos.getZ() - from.getZ());
                if (distance <= blocks) {
                    out.add(new Candidate(chunk, structure, spread, distance));
                }
            }
        }
    }

    /** As {@code ChunkGenerator.getStructureGeneratingAt}. */
    private static boolean present(ServerLevel level, Candidate c) {
        StructureManager manager = level.structureManager();
        StructureCheckResult result = manager.checkStructurePresence(c.chunk, c.structure.value(), c.placement, false);
        if (result != StructureCheckResult.CHUNK_LOAD_NEEDED) {
            return result == StructureCheckResult.START_PRESENT;
        }
        return start(level, c).isValid();
    }

    private static StructureStart start(ServerLevel level, Candidate c) {
        ChunkAccess chunk = level.getChunk(c.chunk.x, c.chunk.z, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), c.structure.value(), chunk);
        return start == null ? StructureStart.INVALID_START : start;
    }
}
