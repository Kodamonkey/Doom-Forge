package dev.doomforge.sorcery.core;

/**
 * Numbers of Convergence, the violet sphere made of two lights.
 *
 * @param fuseTicks   ticks held until both lights become the sphere; letting go before is free
 * @param fullTicks   ticks held until the sphere is at its strongest
 * @param cancelTicks holding longer than this gives up
 */
public record ConvergenceTuning(float cost, int fuseTicks, int fullTicks, int cancelTicks, int cooldownTicks,
        float minDamage, float maxDamage, double speed, double range, boolean breaksBlocks) {
    public static ConvergenceTuning defaults() {
        return new ConvergenceTuning(80, 20, 40, 100, 400, 30, 40, 1.2, 48, false);
    }
}
