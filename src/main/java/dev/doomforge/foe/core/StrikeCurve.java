package dev.doomforge.foe.core;

/**
 * How far into its two key poses a body is at each moment of a blow: raised, while it warns, and struck, once it
 * has landed. Both from 0 to about 1; what is left is the pose of the game. Works for any timing, so that a slower
 * blow is held longer and always swings at the same speed.
 */
public final class StrikeCurve {
    /** Share of the warning it takes to raise the weapon. The rest is held. */
    private static final float RAISING = 0.5f;
    /** How much further back it goes while it holds: a still pose looks frozen. */
    private static final float TENSION = 0.08f;
    /** The swing begins this long before it lands and ends as long after. */
    private static final float SWING = 1.5f;
    /** Share of the rest during which the body stays where the blow left it. */
    private static final float SPENT = 0.4f;

    private StrikeCurve() {}

    /** @param t ticks since the warning began */
    public static float raised(float t, int windup) {
        float raising = Math.max(1f, windup * RAISING);
        float up = Ease.out(t / raising) + TENSION * clamp((t - raising) / Math.max(1f, windup - raising));
        return up * (1 - swing(t, windup));
    }

    public static float struck(float t, int windup, int active, int recovery) {
        float rest = t - (windup + active - 1);
        float held = recovery * SPENT;
        float back = recovery <= 0 ? 0 : clamp((rest - held) / Math.max(1f, recovery - held));
        return swing(t, windup) * (1 - Ease.inOut(back));
    }

    /** How far apart the feet are on the way of a long step forward, from 0 to 1. */
    public static float stride(float t, int windup) {
        return Ease.inOut(clamp((t - windup + Blow.STEP_TICKS) / 2)) * (1 - Ease.inOut(clamp((t - windup) / 3)));
    }

    /** A staggered body: it gives way at once and stands up at the end. */
    public static float slumped(float t, int ticks) {
        float falling = Math.min(3f, ticks / 3f);
        float rising = Math.min(6f, ticks / 3f);
        return Ease.out(t / falling) * (1 - Ease.inOut(clamp((t - ticks + rising) / rising)));
    }

    private static float swing(float t, int windup) {
        float lead = Math.min(SWING, windup * 0.25f);
        return Ease.inOut(clamp((t - windup + lead) / (lead + SWING)));
    }

    private static float clamp(float v) { return Math.clamp(v, 0f, 1f); }

    private static final class Ease {
        static float out(float t) {
            float left = 1 - clamp(t);
            return 1 - left * left;
        }

        static float inOut(float t) { return t * t * (3 - 2 * t); }
    }
}
