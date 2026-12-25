package dev.doomforge.rival;

import dev.doomforge.grave.GraveRule;
import dev.doomforge.grave.GraveSpot;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Whoever kills you waits for you where it happened (fights design, 10.6). */
final class Revenge {
    /** A fall or the lava counts as its work if it was fighting this lately. */
    private static final int STILL_FIGHTING = 100;

    private record Fight(Rival rival, long at) {}

    /** Who each player is fighting. Server thread only. */
    private static final Map<ServerPlayer, Fight> FIGHTS = new WeakHashMap<>();
    /** Who has just killed each player: from the death to its tombstone, in the same tick. */
    private static final Map<ServerPlayer, Rival> KILLERS = new WeakHashMap<>();

    private Revenge() {
    }

    static void fights(Rival rival, ServerPlayer player, long now) {
        FIGHTS.put(player, new Fight(rival, now));
    }

    /** Last of all: another mod may have called the death off. Written at once, for the player may appear far away. */
    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer dead)) {
            return;
        }
        Rival killer = killer(dead, event.getSource());
        FIGHTS.remove(dead);
        KILLERS.remove(dead);
        if (killer == null || !killer.isAlive() || killer.isRemoved()) {
            return;
        }
        if (killer.seeksRevenge()) {
            KILLERS.put(dead, killer);
            killer.await(dead);
        } else if (killer instanceof Guardian) {
            KILLERS.put(dead, killer);
        }
    }

    @Nullable
    private static Rival killer(ServerPlayer dead, DamageSource source) {
        Entity by = source.getEntity();
        if (by instanceof Rival rival) {
            return rival;
        }
        Fight fight = FIGHTS.get(dead);
        boolean nobodyElse = by == null || by == dead;
        return nobodyElse && fight != null && fight.rival.level() == dead.level()
                && dead.level().getGameTime() - fight.at <= STILL_FIGHTING ? fight.rival : null;
    }

    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        tell(event);
    }

    static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        tell(event);
    }

    private static void tell(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WaitingRivals.of(player.server).tell(player);
        }
    }

    /** What the tombstone says of whoever did it, and where it stands if that was a guardian. */
    static final class Epitaph implements GraveRule {
        @Override
        public GraveSpot place(ServerPlayer dead, DamageSource cause, GraveSpot proposed) {
            return KILLERS.get(dead) instanceof Guardian guardian && guardian.arena() != null
                    ? Vigil.grave(dead.serverLevel(), guardian.arena()) : null;
        }

        @Override
        public Component waiting(ServerPlayer dead, DamageSource cause) {
            Rival killer = KILLERS.get(dead);
            return killer == null ? null : killer.getDisplayName();
        }
    }
}
