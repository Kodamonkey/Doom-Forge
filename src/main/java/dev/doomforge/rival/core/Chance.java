package dev.doomforge.rival.core;

/** Where a mind gets its luck from: Minecraft's random source in the game, a seeded one in the tests. */
@FunctionalInterface
public interface Chance {
    /** From 0, included, to 1. */
    float next();

    default boolean of(double probability) { return next() < probability; }

    /** Both ends included. */
    default int between(int least, int most) {
        return most <= least ? least : least + Math.min(most - least, (int) (next() * (most - least + 1)));
    }
}
