package dev.doomforge.anim.core;

/**
 * How far up (0 out of view, 1 in place) something is that comes in for a clip. Clips fade in within a tick,
 * too fast for a hand that comes from below, so it takes its own time to rise. It falls with the clip.
 */
public final class Raise {
    private final float riseTicks;
    private float height;
    private double last = Double.NaN;

    public Raise(float riseTicks) { this.riseTicks = riseTicks; }

    /** Its height now, given how strongly the clip shows. Call it on every frame while there is a clip. */
    public float follow(float weight, double now) {
        float passed = Double.isNaN(last) ? 0f : (float) Math.max(0, now - last);
        last = now;
        height = Math.min(weight, height + passed / riseTicks);
        return height;
    }

    /** Nothing to show: the next time it starts from below. */
    public void drop() {
        height = 0;
        last = Double.NaN;
    }
}
