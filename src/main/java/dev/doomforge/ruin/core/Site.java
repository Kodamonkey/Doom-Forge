package dev.doomforge.ruin.core;

import java.util.Arrays;

/** Whether a piece of land can hold a ruin, from the height of its ground at some points. */
public final class Site {
    private final int[] heights;
    private int count;
    private int lowest = Integer.MAX_VALUE;
    private int highest = Integer.MIN_VALUE;

    public Site(int points) {
        heights = new int[points];
    }

    public void add(int height) {
        heights[count++] = height;
        lowest = Math.min(lowest, height);
        highest = Math.max(highest, height);
    }

    /** Blocks between its highest and its lowest point so far. */
    public int steepness() {
        return count == 0 ? 0 : highest - lowest;
    }

    /**
     * Height of the ground once it is levelled: the middle one, so that as much is filled in as is taken away and a
     * lone hole or mound does not decide.
     */
    public int level() {
        int[] sorted = Arrays.copyOf(heights, count);
        Arrays.sort(sorted);
        return sorted[count / 2];
    }
}
