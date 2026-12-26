package dev.doomforge.combat.core.twinblades;

import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.HitSpec;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** The other blade, which repeats each hit of the chain a moment later. Not thread-safe; one per player and per side. */
public final class SecondEdge {
    public static final int DELAY_TICKS = 2;
    /** Of the damage of the hit it repeats. More than this, and striking without looking beats the Rune Knight. */
    public static final float SHARE = 0.15f;

    private final Deque<Echo> waiting = new ArrayDeque<>();

    /**
     * One cut of the other blade.
     *
     * @param hit   the one of the chain it repeats, from 0
     * @param spec  its numbers: no push of its own
     * @param since when that one began. By now a critical may have taken its place
     */
    public record Echo(long at, int hit, HitSpec spec, long since) {}

    /**
     * A hit of the chain has just made its contact, on somebody or on the air. The critical has no echo.
     *
     * @param since when it began
     */
    public void follow(long now, int hit, HitSpec spec, long since) {
        if (hit == ComboState.CRITICAL) return;
        waiting.add(new Echo(now + DELAY_TICKS, hit,
                new HitSpec(spec.impactTick(), spec.durationTicks(), spec.damageFraction() * SHARE, 0), since));
    }

    /** Those that cut by now, the oldest first. Each is given once. */
    public List<Echo> due(long now) {
        List<Echo> due = new ArrayList<>();
        while (!waiting.isEmpty() && waiting.peek().at <= now) {
            due.add(waiting.remove());
        }
        return due;
    }

    /** Whatever cut the hit, or turned it back, stops the other blade too. */
    public void cancel() { waiting.clear(); }
}
