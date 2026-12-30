package dev.doomforge.story;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Whether a player has something more urgent than listening. */
final class Danger {
    private static final double AROUND = 24;
    private static final int LOOK_EVERY = 5;

    private static final class Seen {
        int looked = -LOOK_EVERY;
        boolean chased;
        int struck = -LOOK_EVERY;

        /** Less than nothing is of another world. */
        static boolean recent(int when, int now) {
            return now >= when && now - when < LOOK_EVERY;
        }
    }

    private static final Map<ServerPlayer, Seen> SEEN = new WeakHashMap<>();

    private Danger() {
    }

    /** Somebody who sees them is after them, or has just struck at them. Enemies behind a wall do not count. */
    static boolean near(ServerPlayer player) {
        Seen seen = SEEN.computeIfAbsent(player, p -> new Seen());
        int now = player.server.getTickCount();
        if (!Seen.recent(seen.looked, now)) {
            seen.looked = now;
            seen.chased = !player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(AROUND),
                    m -> m.isAlive() && m.getTarget() == player && m.hasLineOfSight(player)).isEmpty();
        }
        return seen.chased || Seen.recent(seen.struck, now);
    }

    /** Whether the blow lands or not. */
    static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof LivingEntity by && by != player) {
            SEEN.computeIfAbsent(player, p -> new Seen()).struck = player.server.getTickCount();
        }
    }
}
