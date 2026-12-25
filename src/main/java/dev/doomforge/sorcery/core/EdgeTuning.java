package dev.doomforge.sorcery.core;

/**
 * Numbers of the Arcane Edge, the light that a blade carries for a while.
 *
 * @param durationTicks how long the blade stays lit
 * @param cooldownTicks counted from the cast, not from when the light goes out
 * @param bonusDamage   added to each blow of the lit weapon
 * @param cutDamage     of the cut it launches, to each one it goes through
 * @param cutRange      blocks the cut flies
 * @param cutSpeed      blocks per tick
 * @param cutHalfWidth  blocks from the middle of the cut to each of its horns
 */
public record EdgeTuning(float cost, int durationTicks, int cooldownTicks, float bonusDamage, float cutDamage,
        double cutRange, double cutSpeed, double cutHalfWidth) {
    public static EdgeTuning defaults() {
        return new EdgeTuning(40, 160, 300, 3, 6, 8, 1, 1.2);
    }
}
