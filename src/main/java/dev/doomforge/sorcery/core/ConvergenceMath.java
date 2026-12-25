package dev.doomforge.sorcery.core;

/** How Convergence grows while its key is held, and then in flight. */
public final class ConvergenceMath {
    /** What the hand shows. */
    public enum Phase { FIRST_LIGHT, SECOND_LIGHT, FUSED }

    /** Blocks of radius with which the sphere leaves the hand. */
    public static final float START_RADIUS = 0.4f;
    private static final float WEAKEST_RADIUS = 0.9f;
    private static final float STRONGEST_RADIUS = 1.6f;
    /** Ticks in flight until the sphere is full size. */
    private static final int GROWTH_TICKS = 14;
    /** The server forgets a hold this many ticks after the client must have given it up. */
    public static final int LATE_TICKS = 20;

    private ConvergenceMath() {}

    public static Phase phase(int heldTicks, ConvergenceTuning t) {
        if (heldTicks >= t.fuseTicks()) return Phase.FUSED;
        return heldTicks * 2 >= t.fuseTicks() ? Phase.SECOND_LIGHT : Phase.FIRST_LIGHT;
    }

    /** From 0, just fused or not even that, to 1, at its strongest. */
    public static float power(int heldTicks, ConvergenceTuning t) {
        if (heldTicks < t.fuseTicks()) return 0f;
        int growth = t.fullTicks() - t.fuseTicks();
        return growth <= 0 ? 1f : Math.clamp((float) (heldTicks - t.fuseTicks()) / growth, 0f, 1f);
    }

    public static float damage(int heldTicks, ConvergenceTuning t) {
        return t.minDamage() + (t.maxDamage() - t.minDamage()) * power(heldTicks, t);
    }

    /** How big the sphere is after this long in flight. */
    public static float radius(float flightTicks, float power) {
        float full = WEAKEST_RADIUS + (STRONGEST_RADIUS - WEAKEST_RADIUS) * power;
        float x = Math.clamp(flightTicks / GROWTH_TICKS, 0f, 1f);
        return START_RADIUS + (full - START_RADIUS) * x * (2 - x);
    }

    /**
     * The ticks held that the server believes: what the client claims, capped by the time that really
     * passed plus some slack. 0 if the hold never started or was never let go.
     */
    public static int effectiveHeld(int claimed, long start, long now, int slackTicks, ConvergenceTuning t) {
        if (start < 0 || now - start > t.cancelTicks() + LATE_TICKS) return 0;
        return (int) Math.max(0, Math.min(claimed, now - start + slackTicks));
    }
}
