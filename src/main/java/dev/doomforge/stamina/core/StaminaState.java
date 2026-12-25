package dev.doomforge.stamina.core;

/** One player's stamina: how much is left, and how long until it starts coming back. */
public final class StaminaState {
    /** Adding a tick's share over and over leaves crumbs; they must not refuse a move the bar shows as paid. */
    private static final float CRUMB = 1e-3f;

    private float amount;
    private int regenDelay;

    /** Cleans anything stored or received: NaN and negatives. */
    public StaminaState(float amount, int regenDelay) {
        this.amount = Float.isNaN(amount) ? 0f : Math.max(0f, amount);
        this.regenDelay = Math.max(0, regenDelay);
    }

    public static StaminaState full(StaminaTuning t) {
        return new StaminaState(t.max(), 0);
    }

    public static boolean covers(float amount, float cost) {
        return amount + CRUMB >= cost;
    }

    public float amount() { return amount; }

    public int regenDelay() { return regenDelay; }

    /** Pays the cost and holds the recovery back, or changes nothing if it is not enough. */
    public boolean spend(float cost, StaminaTuning t) {
        if (!covers(amount, cost)) return false;
        if (cost > 0f) {
            amount = Math.max(0f, amount - cost);
            regenDelay = t.regenDelayTicks();
        }
        return true;
    }

    public void tick(StaminaTuning t) {
        if (regenDelay > 0) {
            regenDelay--;
        } else {
            amount = Math.min(t.max(), amount + t.regenPerSecond() / 20f);
        }
    }

    /** Lowers it to a (possibly smaller) maximum, e.g. after a config change. */
    public void clampTo(StaminaTuning t) {
        amount = Math.min(amount, t.max());
    }
}
