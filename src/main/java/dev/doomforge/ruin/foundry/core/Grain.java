package dev.doomforge.ruin.foundry.core;

/** Chance that depends only on where it is asked: a room drawn chunk by chunk comes out the same. */
final class Grain {
    private Grain() {
    }

    static long mix(long seed, long salt) {
        long h = seed + salt * 0x9E3779B97F4A7C15L + 0x632BE59BD9B4E019L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }

    /** From 0 to 1. */
    static double at(long seed, int a, int b, int c) {
        long h = mix(seed, a * 73856093L ^ b * 19349663L ^ c * 83492791L);
        return (h >>> 11) * 0x1.0p-53;
    }

    /** One of {@code n}. */
    static int pick(long seed, long salt, int n) {
        return (int) Math.floorMod(mix(seed, salt), (long) n);
    }
}
