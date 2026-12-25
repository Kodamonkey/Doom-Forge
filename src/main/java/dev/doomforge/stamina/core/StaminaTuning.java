package dev.doomforge.stamina.core;

/** Tunable numbers for stamina; the config layer builds one of these. */
public record StaminaTuning(float max, int regenDelayTicks, float regenPerSecond) {
    public static StaminaTuning defaults() {
        return new StaminaTuning(15f, 20, 3f);
    }
}
