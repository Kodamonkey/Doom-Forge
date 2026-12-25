package dev.doomforge.rival.core;

/** How much more a rival can stop before its guard gives way. */
public final class Posture {
    private PostureTuning tuning;
    private float left;
    private long lastLoss = Long.MIN_VALUE / 2;
    private long brokenUntil = Long.MIN_VALUE / 2;

    public Posture(PostureTuning tuning) {
        this.tuning = tuning;
        this.left = tuning.max();
    }

    public void retune(PostureTuning to) {
        left = left / tuning.max() * to.max();
        tuning = to;
    }

    public PostureTuning tuning() { return tuning; }

    /** From 0 to 1. */
    public float share() { return left / tuning.max(); }

    public boolean broken(long now) { return now < brokenUntil; }

    /** Takes some away. True if that was the end of it; while it is broken nothing more counts. */
    public boolean lose(float amount, long now) {
        if (broken(now) || amount <= 0) return false;
        left = Math.max(0, left - amount);
        lastLoss = now;
        if (left > 0) return false;
        brokenUntil = now + tuning.brokenTicks();
        return true;
    }

    /** Once a tick. */
    public void tick(long now) {
        if (broken(now)) return;
        if (left <= 0) {
            left = tuning.max(); // It stands up again.
        } else if (now - lastLoss > tuning.regenDelay()) {
            left = Math.min(tuning.max(), left + tuning.regenPerSecond() / 20f);
        }
    }

    /** As new. */
    public void restore() {
        left = tuning.max();
        brokenUntil = Long.MIN_VALUE / 2;
    }
}
