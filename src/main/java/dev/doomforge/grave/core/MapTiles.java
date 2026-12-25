package dev.doomforge.grave.core;

import java.util.Arrays;

/**
 * Which chunk each square of the map picture holds, and which one to read next. The picture is a square of
 * {@link #ACROSS} chunks that wraps around: walking only changes the squares that come into view.
 */
public final class MapTiles {
    public static final int ACROSS = 16;
    public static final long NONE = Long.MIN_VALUE;
    /** Ticks until ground already on the map is read again: soon where the player digs, seldom far away. */
    private static final int SOON = 20;
    private static final int SELDOM = 240;
    private static final int NEAR = 1;

    private final long[] held = new long[ACROSS * ACROSS];
    private final long[] readAt = new long[ACROSS * ACROSS];

    @FunctionalInterface
    public interface ChunkTest {
        boolean test(int x, int z);
    }

    @FunctionalInterface
    public interface Square {
        /** Position in the picture, in chunks. */
        void at(int column, int row);
    }

    public MapTiles() {
        clear();
    }

    public void clear() {
        Arrays.fill(held, NONE);
    }

    public static long chunk(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    public static int x(long chunk) {
        return (int) (chunk >> 32);
    }

    public static int z(long chunk) {
        return (int) chunk;
    }

    /** Column or row of the picture where a chunk goes. */
    public static int square(int chunk) {
        return Math.floorMod(chunk, ACROSS);
    }

    private static int index(int x, int z) {
        return square(z) * ACROSS + square(x);
    }

    public boolean holds(int x, int z) {
        return held[index(x, z)] == chunk(x, z);
    }

    public void read(int x, int z, long now) {
        held[index(x, z)] = chunk(x, z);
        readAt[index(x, z)] = now;
    }

    /** Empties the squares in view that still hold a chunk from somewhere else. */
    public void leaveBehind(int x, int z, int radius, Square emptied) {
        for (int cz = z - radius; cz <= z + radius; cz++) {
            for (int cx = x - radius; cx <= x + radius; cx++) {
                int i = index(cx, cz);
                if (held[i] != NONE && held[i] != chunk(cx, cz)) {
                    held[i] = NONE;
                    emptied.at(square(cx), square(cz));
                }
            }
        }
    }

    /** The nearest loaded chunk in view that the map lacks, or {@link #NONE}. */
    public long missing(int x, int z, int radius, ChunkTest loaded) {
        long best = NONE;
        int bestFar = Integer.MAX_VALUE;
        for (int cz = z - radius; cz <= z + radius; cz++) {
            for (int cx = x - radius; cx <= x + radius; cx++) {
                int far = (cx - x) * (cx - x) + (cz - z) * (cz - z);
                if (far < bestFar && !holds(cx, cz) && loaded.test(cx, cz)) {
                    best = chunk(cx, cz);
                    bestFar = far;
                }
            }
        }
        return best;
    }

    /** The loaded chunk in view whose time to be read again passed the longest ago, or {@link #NONE}. */
    public long old(int x, int z, int radius, long now, ChunkTest loaded) {
        long best = NONE;
        long bestLate = -1;
        for (int cz = z - radius; cz <= z + radius; cz++) {
            for (int cx = x - radius; cx <= x + radius; cx++) {
                boolean near = Math.abs(cx - x) <= NEAR && Math.abs(cz - z) <= NEAR;
                long late = now - readAt[index(cx, cz)] - (near ? SOON : SELDOM);
                if (late > bestLate && holds(cx, cz) && loaded.test(cx, cz)) {
                    best = chunk(cx, cz);
                    bestLate = late;
                }
            }
        }
        return best;
    }
}
