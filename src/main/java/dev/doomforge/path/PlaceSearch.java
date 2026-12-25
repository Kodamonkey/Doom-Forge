package dev.doomforge.path;

import dev.doomforge.murk.Murk;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.path.core.Road.Leg;
import dev.doomforge.ruin.Standing;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

/**
 * Finds the places of the road from near to far without loading or generating a chunk. {@code locate} asks about each
 * one in the server's thread, and every question may cost it a tenth of a second or more: a ruin looks at a lot of
 * ground before it settles, and far away the file of the region has to be opened. Here both are done by other threads.
 * Only for structures scattered with {@code random_spread} and alone in their set, which are all of this mod's.
 */
public final class PlaceSearch {
    /** @param at the exact place, with its height */
    public record Found(PlaceKind kind, BlockPos at, ChunkPos chunk, Structure structure) {
    }

    /** Blocks from the middle of its chunk in which a heart may stand, and between the points that are looked at. */
    private static final int FOG_FAR = 48;
    private static final int FOG_STEP = 16;

    private record Candidate(PlaceKind kind, ChunkPos chunk, Structure structure, double score) {
    }

    private final ServerLevel level;
    private final List<BlockPos> lit;
    /** One thread at a time, each after the other is done. */
    private final Deque<Candidate> left;
    private volatile boolean cancelled;

    /**
     * @param legs what would do and how much its distance weighs
     * @param skip those that are not wanted, by what the search says of a place before knowing it well: a point at
     *             most {@link PlaceKind#around} blocks away
     * @param lit  forges whose ruins are not wanted either. Those can stand so near each other that only their exact
     *             places tell them apart
     */
    public PlaceSearch(ServerLevel level, BlockPos from, int blocks, List<Leg> legs, BiPredicate<PlaceKind, BlockPos> skip,
            List<BlockPos> lit) {
        this.level = level;
        this.lit = lit;
        List<Candidate> all = new ArrayList<>();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        for (Leg leg : legs) {
            Places.structure(level, leg.kind()).ifPresent(structure -> {
                for (StructurePlacement placement : state.getPlacementsForStructure(structure)) {
                    if (placement instanceof RandomSpreadStructurePlacement spread) {
                        add(all, leg, structure.value(), spread, state.getLevelSeed(), from, blocks, skip);
                    }
                }
            });
        }
        all.sort(Comparator.comparingDouble(Candidate::score));
        left = new ArrayDeque<>(all);
    }

    private static void add(List<Candidate> out, Leg leg, Structure structure, RandomSpreadStructurePlacement spread,
            long seed, BlockPos from, int blocks, BiPredicate<PlaceKind, BlockPos> skip) {
        int chunkX = SectionPos.blockToSectionCoord(from.getX());
        int chunkZ = SectionPos.blockToSectionCoord(from.getZ());
        int rings = blocks / (spread.spacing() * 16) + 1;
        for (int i = -rings; i <= rings; i++) {
            for (int j = -rings; j <= rings; j++) {
                ChunkPos chunk = spread.getPotentialStructureChunk(seed, chunkX + i * spread.spacing(),
                        chunkZ + j * spread.spacing());
                BlockPos pos = spread.getLocatePos(chunk);
                double distance = Math.hypot(pos.getX() - from.getX(), pos.getZ() - from.getZ());
                if (distance <= blocks && !skip.test(leg.kind(), pos)) {
                    out.add(new Candidate(leg.kind(), chunk, structure, distance * leg.weight()));
                }
            }
        }
    }

    /** The next place that the land holds. It only works out the land, so any thread may ask. */
    public Optional<Found> next() {
        for (Candidate next = left.poll(); next != null && !cancelled; next = left.poll()) {
            Candidate c = next;
            Optional<BlockPos> at = c.kind == PlaceKind.HEART && !fogNear(c.chunk) ? Optional.empty()
                    : Places.exact(level, c.structure, c.chunk);
            if (at.isPresent() && (c.kind != PlaceKind.FORGE || lit.stream().noneMatch(f -> Places.isForgeOf(at.get(), f)))) {
                return at.map(p -> new Found(c.kind, p, c.chunk, c.structure));
            }
        }
        return Optional.empty();
    }

    /** A heart looks at all of its ground before it knows that there is no fog over it. This is much quicker. */
    private static boolean fogNear(ChunkPos chunk) {
        for (int i = -FOG_FAR; i <= FOG_FAR; i += FOG_STEP) {
            for (int j = -FOG_FAR; j <= FOG_FAR; j += FOG_STEP) {
                if (Murk.born(chunk.getMiddleBlockX() + i, chunk.getMiddleBlockZ() + j) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether it is in the world or will be: not if its land was made before this mod was there. Asked in the server's
     * thread. The answer may come from the thread that reads the saved chunks, which nobody has to wait for.
     */
    public CompletableFuture<Boolean> isThere(Found found) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(found.chunk.x, found.chunk.z);
        if (chunk != null) {
            StructureStart start = chunk.getStartForStructure(found.structure);
            return CompletableFuture.completedFuture(start != null && start.isValid());
        }
        ResourceLocation id = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(found.structure);
        CollectFields saved = new CollectFields(new FieldSelector("structures", CompoundTag.TYPE, "starts"),
                new FieldSelector("Level", "Structures", CompoundTag.TYPE, "Starts"));
        boolean builds = !(found.structure instanceof Standing ours) || ours.builds();
        return level.getChunkSource().chunkScanner().scanChunk(found.chunk, saved)
                .handle((nothing, unreadable) -> unreadable == null && holds(saved.getResult(), String.valueOf(id), builds));
    }

    /**
     * @param chunk  what is saved of it, empty if nobody has been there
     * @param builds new land gets it
     */
    private static boolean holds(@Nullable Tag chunk, String structure, boolean builds) {
        if (!(chunk instanceof CompoundTag tag)) {
            return builds;
        }
        if (tag.contains("Level", Tag.TAG_COMPOUND)) {
            return false; // As Minecraft 1.17 saved them.
        }
        CompoundTag structures = tag.getCompound("structures");
        if (!structures.contains("starts", Tag.TAG_COMPOUND)) {
            return builds; // Not that far in the making.
        }
        CompoundTag start = structures.getCompound("starts").getCompound(structure);
        return !start.isEmpty() && !StructureStart.INVALID_START_ID.equals(start.getString("id"));
    }

    void cancel() {
        cancelled = true;
    }
}
