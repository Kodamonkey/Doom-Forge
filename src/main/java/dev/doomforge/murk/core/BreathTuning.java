package dev.doomforge.murk.core;

/**
 * @param maxTicks    how long a full breath lasts inside
 * @param refillTicks from empty to full, outside
 * @param hurtEvery   ticks between wounds once it runs out
 */
public record BreathTuning(int maxTicks, int refillTicks, int hurtEvery) {
    public static BreathTuning defaults() {
        return new BreathTuning(5 * 60 * 20, 30 * 20, 20);
    }

    /** Per tick of holding it: a full one is held for twelve seconds. */
    public float heldCost() {
        return maxTicks / (12 * 20F);
    }

    /** Of each blow. */
    public float blowCost() {
        return maxTicks / 4F;
    }

    /** The last of it, which in the fog is only for breathing. From here on it is short. */
    public float reserve() {
        return Math.min(60 * 20, maxTicks / 3F);
    }
}
