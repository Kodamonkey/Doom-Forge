package dev.doomforge.sorcery.core;

import java.util.function.BiFunction;

/**
 * The space around whoever holds Farness: the closer something is, the less of its approach is left, down
 * to nothing before it touches the body.
 */
public final class FarnessRules {
    /** Blocks from the body at which nothing gets any closer. Out of reach of a mob's fists. */
    private static final double HOLD = 1.0;
    /** The same for a small radius, as a share of it. */
    private static final double HOLD_SHARE = 0.3;
    /** A tick's movement is taken in steps, so that a fast arrow slows down on its way like a slow one. */
    private static final int STEPS = 16;

    private FarnessRules() {}

    public static double hold(double radius) { return Math.min(HOLD, radius * HOLD_SHARE); }

    /** Share of an approach left at this distance from the body: 1 at the radius, 0 at {@link #hold}. */
    public static double slowdown(double distance, double radius) {
        double hold = hold(radius);
        double x = Math.clamp((distance - hold) / (radius - hold), 0.0, 1.0);
        return x * x * (3 - 2 * x);
    }

    /**
     * How far something that flies gets this tick. All of its movement slows down, so it hangs in the air
     * pointing where it was going. What moves away is free.
     *
     * @param body the body, with room for what flies (see {@link Box#grow})
     */
    public static Vec hang(Vec from, Vec motion, Box body, double radius) {
        return walk(from, motion, (at, step) -> {
            Vec out = body.outwards(at);
            if (out.equals(Vec.ZERO)) return Vec.ZERO;
            double approach = -step.dot(out);
            return approach <= 0 ? step : step.scale(left(approach, body.distance(at), radius));
        });
    }

    /**
     * How far something that walks gets this tick. Only its approach slows down: it can go round the
     * body, leave, or be thrown away.
     */
    public static Vec holdOff(Vec from, Vec motion, Box body, double radius) {
        return walk(from, motion, (at, step) -> {
            Vec out = body.outwards(at);
            double approach = -step.dot(out);
            if (approach <= 0) return step;
            return step.plus(out.scale(approach * (1 - left(approach, body.distance(at), radius))));
        });
    }

    /** The slowdown, and never more than half of what is left: no speed gets across in one step. */
    private static double left(double approach, double distance, double radius) {
        double room = Math.max(0, distance - hold(radius));
        return Math.min(slowdown(distance, radius), room / 2 / approach);
    }

    /**
     * Blows, shots and explosions from outside never arrive. Falling, burning, drowning or starving come
     * from nowhere, and nobody is safe from their own spells.
     */
    public static boolean blocks(boolean own, boolean hasOrigin, boolean unstoppable) {
        return hasOrigin && !own && !unstoppable;
    }

    private static Vec walk(Vec from, Vec motion, BiFunction<Vec, Vec, Vec> rule) {
        Vec step = motion.scale(1.0 / STEPS);
        Vec at = from;
        for (int i = 0; i < STEPS; i++) at = at.plus(rule.apply(at, step));
        return at.subtract(from);
    }
}
