package dev.doomforge.progress.core;

/** What it takes to temper a weapon and what it gives (first version design, 8). */
public final class Tempering {
    public static final int MAX_LEVEL = 5;

    private Tempering() {}

    public static int clamp(int level) {
        return Math.clamp(level, 0, MAX_LEVEL);
    }

    /** Vesperite ingots to go from this level to the next: as many as the level reached. */
    public static int cost(int level) {
        return level + 1;
    }

    /** Extra damage, as a share of the weapon's. */
    public static double bonus(int level, double perLevel) {
        return clamp(level) * perLevel;
    }
}
