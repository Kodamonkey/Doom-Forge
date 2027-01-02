package dev.doomforge.path;

import dev.doomforge.camp.Camps;
import dev.doomforge.path.core.KnownPlaces;
import dev.doomforge.path.core.KnownPlaces.Known;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.progress.GuideEmberItem;
import dev.doomforge.progress.PlayerProgress;
import dev.doomforge.progress.ProgressAttachments;
import it.unimi.dsi.fastutil.longs.LongIterator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Notices the places of the road that a player comes near to. Only asks the chunks that are there already. */
final class Surroundings {
    /** Chunks around the player's. */
    private static final int CHUNKS = 3;
    /** Blocks from its middle, or from its gate, at which a place has been seen. */
    private static final double NEAR = 56;
    private static final int MOST_REMEMBERED = 512;

    private record Start(PlaceKind kind, long chunk) {
    }

    /** Where each one is exactly, which takes a moment to work out. */
    private static final Map<Start, CompletableFuture<BlockPos>> EXACT = new HashMap<>();

    private Surroundings() {
    }

    static void look(ServerPlayer player) {
        if (player.level().dimension() != Level.OVERWORLD || player.isSpectator()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        arrive(player);
        PlayerPath path = PlayerPath.of(player);
        PlayerProgress progress = ProgressAttachments.of(player);
        KnownPlaces places = path.places();
        for (PlaceKind kind : PlaceKind.values()) {
            Optional<? extends Structure> structure = Places.structure(level, kind).map(h -> h.value());
            if (structure.isPresent()) {
                places = near(player, level, kind, structure.get(), places);
            }
        }
        places = places.look(p -> {
            BlockPos at = new BlockPos(p.x(), p.y(), p.z());
            return p.kind() == PlaceKind.FORGE ? PathGuide.knows(progress, level, at)
                    : ClearedPlaces.isCleared(level, p.kind(), at) && !(p.kind() == PlaceKind.BASTION && heldAgain(level, at));
        });
        if (places != path.places()) {
            player.setData(PlayerPath.DATA, path.with(places));
        }
    }

    /** Its guardian has fallen, but others have moved in. */
    private static boolean heldAgain(ServerLevel level, BlockPos bastion) {
        return Camps.held(level.getServer()).filter(at -> Places.within(PlaceKind.BASTION, bastion, at.getX(), at.getZ())).isPresent();
    }

    private static KnownPlaces near(ServerPlayer player, ServerLevel level, PlaceKind kind, Structure structure, KnownPlaces places) {
        ChunkPos here = player.chunkPosition();
        for (int i = -CHUNKS; i <= CHUNKS; i++) {
            for (int j = -CHUNKS; j <= CHUNKS; j++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(here.x + i, here.z + j);
                if (chunk == null) {
                    continue;
                }
                for (LongIterator starts = chunk.getReferencesForStructure(structure).iterator(); starts.hasNext(); ) {
                    BlockPos at = exact(level, kind, structure, starts.nextLong());
                    if (at != null && Math.hypot(at.getX() + 0.5 - player.getX(), at.getZ() + 0.5 - player.getZ()) <= NEAR) {
                        places = places.with(new Known(kind, at.getX(), at.getY(), at.getZ(), false));
                    }
                }
            }
        }
        return places;
    }

    /** Null the first times it is asked for: working it out may take a tenth of a second, so another thread does it. */
    @Nullable
    private static BlockPos exact(ServerLevel level, PlaceKind kind, Structure structure, long chunk) {
        if (EXACT.size() > MOST_REMEMBERED) {
            EXACT.clear();
        }
        return EXACT.computeIfAbsent(new Start(kind, chunk), s -> CompletableFuture.supplyAsync(() -> {
            ChunkPos start = new ChunkPos(chunk);
            return Places.exact(level, structure, start).orElseGet(() -> start.getMiddleBlockPosition(level.getSeaLevel()));
        }, Util.backgroundExecutor())).getNow(null);
    }

    /** The spark has done its work. */
    private static void arrive(ServerPlayer player) {
        PlayerProgress progress = ProgressAttachments.of(player);
        Optional<GlobalPos> spark = progress.lastSpark();
        if (spark.isPresent() && spark.get().dimension() == player.level().dimension()
                && Math.hypot(spark.get().pos().getX() + 0.5 - player.getX(), spark.get().pos().getZ() + 0.5 - player.getZ())
                        <= GuideEmberItem.ARRIVED) {
            progress.setLastSpark(null);
            ProgressAttachments.sync(player);
        }
    }

    static void onServerStopped(ServerStoppedEvent event) {
        EXACT.clear();
    }
}
