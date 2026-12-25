package dev.doomforge.murk;

import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.MurkSpawns.Dweller;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Fills the fog around each player who is inside, by day and by night. They come out where the fog still
 * hides them, never where something keeps it clear.
 */
public final class MurkDwellers {
    private static final int EVERY_TICKS = 60;
    private static final int NEAREST = 26;
    private static final int FURTHEST = 44;
    /** Those within this many blocks count towards the most there can be. */
    private static final double COUNTED = 56;
    private static final int TRIES = 6;
    private static final int GROUND_REACH = 12;
    private static final double THICK_ENOUGH = 0.7;

    private MurkDwellers() {
    }

    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (player.tickCount + player.getId()) % EVERY_TICKS == 0 && MurkBreath.isLosing(player)
                && player.level().getDifficulty() != Difficulty.PEACEFUL
                && player.level().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            populate(player, MurkSpawns.dwellers());
        }
    }

    /** One pack at most. Returns how many came out. */
    public static int populate(ServerPlayer player, List<Dweller> kinds) {
        int room = MurkConfig.dwellersPerPlayer();
        if (kinds.isEmpty() || room == 0) {
            return 0;
        }
        ServerLevel level = player.serverLevel();
        Set<EntityType<?>> types = kinds.stream().flatMap(k -> Stream.concat(Stream.of(k.type()), k.with().stream()))
                .collect(Collectors.toSet());
        room -= level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(COUNTED),
                m -> types.contains(m.getType()) && !m.isPersistenceRequired()).size();
        if (room <= 0) {
            return 0;
        }
        Dweller kind = pick(kinds, level);
        int pack = Math.min(room, kind.min() + level.random.nextInt(kind.max() - kind.min() + 1));
        for (int i = 0; i < TRIES; i++) {
            BlockPos middle = place(level, MurkSpawns.ring(level.random, player.blockPosition(), NEAREST, FURTHEST), kind.type());
            if (middle == null || level.hasNearbyAlivePlayer(middle.getX(), middle.getY(), middle.getZ(), NEAREST - 4)) {
                continue;
            }
            List<EntityType<?>> all = new ArrayList<>(Collections.nCopies(pack, kind.type()));
            kind.with().stream().filter(MurkSpawns::allowed).limit(room - pack).forEach(all::add);
            int came = 0;
            for (EntityType<?> type : all) {
                BlockPos at = came == 0 ? middle : place(level, middle.offset(level.random.nextInt(5) - 2, 0,
                        level.random.nextInt(5) - 2), type);
                came += at != null && MurkSpawns.spawn(level, type, at, MobSpawnType.NATURAL) != null ? 1 : 0;
            }
            return came;
        }
        return 0;
    }

    private static BlockPos place(ServerLevel level, BlockPos near, EntityType<?> type) {
        BlockPos at = MurkSpawns.ground(level, near, type, GROUND_REACH);
        return at != null && Murk.at(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5) >= THICK_ENOUGH ? at : null;
    }

    private static Dweller pick(List<Dweller> kinds, ServerLevel level) {
        int ticket = level.random.nextInt(kinds.stream().mapToInt(Dweller::weight).sum());
        for (Dweller kind : kinds) {
            ticket -= kind.weight();
            if (ticket < 0) {
                return kind;
            }
        }
        return kinds.getLast();
    }
}
