package dev.doomforge.murk.core;

/** The time somebody can still spend in the fog. Holding the breath and blowing take it from the same place. */
public final class BreathState {
    private float left;
    private int choking;
    private boolean holding;

    public BreathState(float left, int choking) {
        this(left, choking, false);
    }

    public BreathState(float left, int choking, boolean holding) {
        this.holding = holding;
        this.left = Float.isFinite(left) ? Math.max(0, left) : 0;
        this.choking = Math.max(0, choking);
    }

    public static BreathState full(BreathTuning tuning) {
        return new BreathState(tuning.maxTicks(), 0);
    }

    /** One tick. Returns whether it wounds now. */
    public boolean tick(boolean inside, BreathTuning tuning) {
        if (holding && inside && left <= tuning.reserve()) {
            holding = false; // They have walked into the fog.
        }
        if (holding) {
            spend(inside ? Math.max(1, tuning.heldCost()) : tuning.heldCost(), inside, tuning);
            return false;
        }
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

    /** @return whether there is anything to hold */
    public boolean hold(boolean inside, BreathTuning tuning) {
        holding = left > floor(inside, tuning);
        return holding;
    }

    public void letGo() {
        holding = false;
    }

    public boolean holding() {
        return holding;
    }

    /** @return whether there was enough; if not, nothing changes */
    public boolean blow(boolean inside, BreathTuning tuning) {
        if (left - tuning.blowCost() < floor(inside, tuning)) {
            return false;
        }
        left -= tuning.blowCost();
        holding = false;
        return true;
    }

    /** An effort while holding it: as much as this many ticks more. */
    public void spendHeld(int ticks, boolean inside, BreathTuning tuning) {
        if (holding) {
            spend(ticks * tuning.heldCost(), inside, tuning);
        }
    }

    private void spend(float much, boolean inside, BreathTuning tuning) {
        choking = 0;
        float floor = floor(inside, tuning);
        left = Math.max(floor, Math.min(tuning.maxTicks(), left) - much);
        holding = left > floor;
    }

    /** What nobody gives away in the fog: it is their way out. */
    private static float floor(boolean inside, BreathTuning tuning) {
        return inside ? tuning.reserve() : 0;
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
