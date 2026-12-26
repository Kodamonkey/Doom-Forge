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
    public boolean spend(float cost, StaminaTuning t) { return spend(cost, 0, t); }

    /** Like {@link #spend(float, StaminaTuning)}, counting on what the next {@code lateTicks} would have brought. */
    public boolean spend(float cost, int lateTicks, StaminaTuning t) {
        if (!covers(amount + late(lateTicks, t), cost)) return false;
        if (cost > 0f) {
            amount = Math.max(0f, amount - cost);
            regenDelay = t.regenDelayTicks();
        }
        return true;
    }

    /** Like {@link #spend(float, int, StaminaTuning)}, but the recovery goes on. */
    public boolean spendLightly(float cost, int lateTicks, StaminaTuning t) {
        if (!covers(amount + late(lateTicks, t), cost)) return false;
        amount = Math.max(0f, amount - cost);
        return true;
    }

    /** Whether it is enough to pay this. */
    public boolean covers(float cost) { return covers(amount, cost); }

    /**
     * What a client may have ahead of the server when its request arrives this many ticks after both should
     * have counted them. Without it, a move asked for just as the bar gets there is refused.
     */
    public static float late(int ticks, StaminaTuning t) { return ticks * t.regenPerSecond() / 20f; }

    /** All of it gone at once, and the recovery held back. */
    public void drain(StaminaTuning t) {
        amount = 0f;
        regenDelay = t.regenDelayTicks();
    }

    /** Gives some back at once. */
    public void restore(float gained, StaminaTuning t) { amount = Math.min(t.max(), amount + Math.max(0f, gained)); }

    public void tick(StaminaTuning t) { tick(true, t); }

    /** @param recovering false while something, like a raised guard, keeps the stamina from coming back */
    public void tick(boolean recovering, StaminaTuning t) {
        if (regenDelay > 0) {
            regenDelay--;
        } else if (recovering) {
            amount = Math.min(t.max(), amount + t.regenPerSecond() / 20f);
        }
    }

    /** Lowers it to a (possibly smaller) maximum, e.g. after a config change. */
    public void clampTo(StaminaTuning t) {
        amount = Math.min(amount, t.max());
    }
}
