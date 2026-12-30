package dev.doomforge.foe;

import dev.doomforge.combat.core.Defended;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.server.ServerDelay;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.BlowWait;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A blow that has landed, kept as it was. Whoever plays from afar sees it land later, and what they did then takes as
 * long to get here: each one is looked at when that has arrived, and the blow hurts all of them in the same tick, that
 * of the furthest one. With nobody far away that is at once.
 */
final class PendingBlow {
    /** What somebody may still move towards it while it waits. */
    private static final double ROOM = 4;
    /** Whoever was this near may have just dashed out of it. */
    private static final double AROUND = 8;

    /**
     * Somebody when they saw it land.
     *
     * @param defended what stopped it; null for whoever is not a player, or was out of reach
     * @param stepped  they had just dashed out of it
     */
    record Seen(boolean reached, @Nullable Defended defended, boolean stepped) {
        private boolean parried() {
            return defended != null && defended.by() == Defense.PARRY;
        }
    }

    final Blow blow;
    final int index;
    final LivingEntity target;
    final Vec3 at;
    final float yaw;
    /** Whom it has hurt or who has already had a reward for it. The attack forgets its own when its next blow begins. */
    final Set<LivingEntity> settled = new HashSet<>();
    /** Somebody has turned it back. */
    boolean cut;
    private final boolean waited;
    private final long lastLook;
    /** When each one is looked at. */
    private final Map<LivingEntity, Long> looks = new LinkedHashMap<>();
    private final Map<LivingEntity, Seen> seen = new LinkedHashMap<>();

    PendingBlow(Mob mob, Blow blow, int index, LivingEntity target, float yaw) {
        this.blow = blow;
        this.index = index;
        this.target = target;
        this.yaw = yaw;
        at = mob.position();
        double reach = blow.shape().reach();
        Map<LivingEntity, Integer> delays = new LinkedHashMap<>();
        List<BlowWait.Near> near = new ArrayList<>();
        for (Player each : mob.level().players()) {
            if (each instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                boolean meant = blow.sweeping() || player == target;
                int delay = ServerDelay.ticks(player);
                near.add(new BlowWait.Near(player.getX(), player.getZ(), delay, meant && Turns.distance(mob, player) <= reach + ROOM));
                if (meant && Turns.distance(mob, player) <= reach + AROUND) {
                    delays.put(player, delay);
                }
            }
        }
        delays.putIfAbsent(target, 0);
        int wait = BlowWait.ticks(near);
        long now = mob.level().getGameTime();
        waited = wait > 0;
        lastLook = now + wait;
        delays.forEach((who, delay) -> looks.put(who, now + Math.min(delay, wait)));
    }

    /** Shots, leaps and charges do not wait: they are somewhere else in the next tick. */
    static boolean waits(Blow blow) {
        BlowShape.Kind kind = blow.shape().kind();
        return blow.active() == 1 && (kind == BlowShape.Kind.CONE || kind == BlowShape.Kind.LINE);
    }

    boolean waited() {
        return waited;
    }

    /** It may hurt this one. */
    boolean asks(LivingEntity who) {
        return looks.containsKey(who);
    }

    /** Who has to be looked at now. */
    List<LivingEntity> due(long now) {
        return looks.entrySet().stream().filter(e -> e.getValue() <= now && !seen.containsKey(e.getKey()))
                .map(Map.Entry::getKey).toList();
    }

    void saw(LivingEntity who, Seen how) {
        seen.put(who, how);
    }

    Seen seen(LivingEntity who) {
        return seen.get(who);
    }

    boolean over(long now) {
        return now >= lastLook;
    }

    /** Whoever parries it first: that saves the others. */
    List<LivingEntity> reached() {
        return seen.keySet().stream().filter(who -> seen.get(who).reached())
                .sorted(Comparator.comparing(who -> !seen.get(who).parried())).toList();
    }

    List<ServerPlayer> stepped() {
        return seen.keySet().stream().filter(who -> seen.get(who).stepped()).map(who -> (ServerPlayer) who).toList();
    }
}
