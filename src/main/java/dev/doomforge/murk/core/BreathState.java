package dev.doomforge.murk.core;

/** The time somebody can still spend in the fog. */
public final class BreathState {
    private float left;
    private int choking;

    public BreathState(float left, int choking) {
        this.left = Float.isFinite(left) ? Math.max(0, left) : 0;
        this.choking = Math.max(0, choking);
    }

    public static BreathState full(BreathTuning tuning) {
        return new BreathState(tuning.maxTicks(), 0);
    }

    /** One tick. Returns whether it wounds now. */
    public boolean tick(boolean inside, BreathTuning tuning) {
        if (!inside) {
            choking = 0;
            left = Math.min(tuning.maxTicks(), left + (float) tuning.maxTicks() / tuning.refillTicks());
            return false;
        }
        left = Math.max(0, Math.min(tuning.maxTicks(), left) - 1);
        if (left > 0) {
            choking = 0;
            return false;
        }
        if (++choking < tuning.hurtEvery()) {
            return false;
        }
        choking = 0;
        return true;
    }

    public boolean isFull(BreathTuning tuning) {
        return left >= tuning.maxTicks();
    }

    /** Ticks. */
    public float left() {
        return left;
    }

    public int choking() {
        return choking;
    }

    public void set(float ticks) {
        left = Math.max(0, ticks);
        choking = 0;
    }
}
