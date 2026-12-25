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
}
