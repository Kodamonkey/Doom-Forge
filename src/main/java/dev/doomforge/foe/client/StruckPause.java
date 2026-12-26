package dev.doomforge.foe.client;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.core.DrawClock;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.StrikePhase;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;

/**
 * Creatures whose blow or stagger is held for a moment because something has just hit them. Only their models ask.
 * Whoever is warning a blow is never held: its warning says when it lands.
 */
public final class StruckPause {
    private static final Map<LivingEntity, DrawClock> CLOCKS = new WeakHashMap<>();

    private StruckPause() {
    }

    public static void hold(LivingEntity entity, float ticks) {
        if (!warns(entity, 0)) {
            CLOCKS.computeIfAbsent(entity, e -> new DrawClock()).hold(AnimClock.ticks(), ticks);
        }
    }

    /** The partial tick to pose its move with: this one, or less, even below 0, while it is behind. */
    public static float partial(LivingEntity entity, float partialTick) {
        DrawClock clock = CLOCKS.get(entity);
        if (clock == null) {
            return partialTick;
        }
        if (warns(entity, partialTick)) {
            clock.clear();
        }
        return partialTick - clock.delay(AnimClock.ticks() + (double) partialTick);
    }

    private static boolean warns(LivingEntity entity, float partialTick) {
        FoeMove move = FoeMove.of(entity);
        return move != null && move.phase(entity, partialTick) == StrikePhase.WINDUP;
    }
}
