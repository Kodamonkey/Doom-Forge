package dev.doomforge.sorcery.core;

/** Numbers of Farness, the barrier that nothing manages to cross while it is held. */
public record FarnessTuning(float startCost, float costPerSecond, int cooldownTicks, double radius) {
    public static FarnessTuning defaults() { return new FarnessTuning(5, 12, 20, 3.5); }
}
