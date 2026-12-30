package dev.doomforge.combat.core;

import java.util.Arrays;

/** The last measures of something that jumps about, and the one in the middle of them. */
final class LastFew {
    private static final int KEPT = 8;

    private final long[] values = new long[KEPT];
    private int added;

    void add(long value) { values[added++ % KEPT] = value; }

    boolean isEmpty() { return added == 0; }

    long middle() {
        long[] sorted = Arrays.copyOf(values, Math.min(added, KEPT));
        Arrays.sort(sorted);
        return sorted[sorted.length / 2];
    }
}
