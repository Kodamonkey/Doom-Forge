package dev.doomforge.path;

import dev.doomforge.deep.DeepHall;
import dev.doomforge.deep.Hall;
import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.mobility.core.SmoothZones;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.rival.Arena;
import dev.doomforge.rival.Guardian;
import dev.doomforge.ruin.RuinPiece;
import dev.doomforge.ruin.core.RuinKind;
import dev.doomforge.ruin.core.Spot;
import it.unimi.dsi.fastutil.longs.LongIterator;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * The places around a player whose edges nobody can hold on to: the outside of a veiled tower until its guardian falls,
 * and wherever a guardian fights. Nothing of it is saved, so it works in any world. Only asks the chunks that are there.
 */
public final class SmoothGround {
    private static final int NEAR = 48;
    private static final int CHUNKS = 3;
    private static final Spot MIDDLE = new Spot(0, 0, 0);

    private SmoothGround() {
    }

    public static SmoothZones around(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<SmoothZones.Zone> zones = new ArrayList<>();
        if (level.dimension() == Level.OVERWORLD) {
            towers(player, level, zones);
        }
        if (Hall.is(level) && DeepHall.smith() != null && DeepHall.smith().fighting()) {
            zones.add(SmoothZones.arena(Hall.MIDDLE.x, Hall.MIDDLE.y, Hall.MIDDLE.z, HallPlan.FLOOR));
        }
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(NEAR),
                e -> e instanceof Guardian && e.isAlive())) {
            Arena arena = ((Guardian) one).arena();
            if (arena != null) {
                BlockPos at = arena.centre();
                zones.add(SmoothZones.arena(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, arena.radius()));
            }
        }
        return zones.isEmpty() ? SmoothZones.NONE : new SmoothZones(zones);
    }

    private static void towers(ServerPlayer player, ServerLevel level, List<SmoothZones.Zone> zones) {
        Structure tower = Places.structure(level, PlaceKind.TOWER).map(h -> (Structure) h.value()).orElse(null);
        if (tower == null) {
            return;
        }
        ChunkPos here = player.chunkPosition();
        List<Long> seen = new ArrayList<>();
        for (int i = -CHUNKS; i <= CHUNKS; i++) {
            for (int j = -CHUNKS; j <= CHUNKS; j++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(here.x + i, here.z + j);
                if (chunk == null) {
                    continue;
                }
                for (LongIterator starts = chunk.getReferencesForStructure(tower).iterator(); starts.hasNext(); ) {
                    long at = starts.nextLong();
                    if (!seen.contains(at)) {
                        seen.add(at);
                        tower(player, level, tower, new ChunkPos(at), zones);
                    }
                }
            }
        }
    }

    private static void tower(ServerPlayer player, ServerLevel level, Structure tower, ChunkPos from, List<SmoothZones.Zone> zones) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(from.x, from.z);
        StructureStart start = chunk == null ? null : chunk.getStartForStructure(tower);
        if (start == null || !start.isValid()) {
            return;
        }
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof RuinPiece ruin && ruin.kind() == RuinKind.VEILED_TOWER) {
                BlockPos at = ruin.at(MIDDLE);
                if (Math.hypot(at.getX() + 0.5 - player.getX(), at.getZ() + 0.5 - player.getZ()) <= NEAR
                        && !ClearedPlaces.isCleared(level, PlaceKind.TOWER, at)) {
                    zones.add(SmoothZones.tower(at.getX() + 0.5, at.getY(), at.getZ() + 0.5));
                }
            }
        }
    }
}
