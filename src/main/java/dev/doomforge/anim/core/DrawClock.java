package dev.doomforge.anim.core;

/**
 * How late a body is drawn. An impact holds its drawing back for a moment, and then it hurries until it is on time
 * again. Only what draws reads it: no rule, no button and no contact waits for it. Times are ticks plus the partial tick.
 */
public final class DrawClock {
    /** How fast the drawing goes while it is held, and then until it has caught up. */
    private static final float HELD = 0.1f;
    private static final float HURRYING = 1.5f;

    private double since = Double.NEGATIVE_INFINITY;
    private float pause;
    /** How late it already was when the impact came. */
    private float already;

    /** An impact now. The same blow may say so once for each thing it touches: it still is one pause, the longest. */
    public void hold(double now, float ticks) {
        if (now != since) {
            already = delay(now);
            since = now;
            pause = 0;
        }
        pause = Math.max(pause, ticks);
    }

    /** Ticks that the drawing is behind, never below 0. */
    public float delay(double now) {
        float passed = (float) (now - since);
        if (passed <= 0) return already;
        float held = already + (1 - HELD) * Math.min(passed, pause);
        return Math.max(0, held - (HURRYING - 1) * Math.max(0, passed - pause));
    }

    /** On time from now on. */
    public void clear() {
        already = 0;
        pause = 0;
        since = Double.NEGATIVE_INFINITY;
    }
}
