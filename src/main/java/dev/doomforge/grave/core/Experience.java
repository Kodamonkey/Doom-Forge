package dev.doomforge.grave.core;

/** Experience as points, so that all of it can be put away and given back. Same curve as Minecraft's. */
public final class Experience {
    /** Past this level the points stop being exact, and nobody gets there by playing. */
    private static final int TOP_LEVEL = 1_000_000;

    private Experience() {
    }

    /** Points between this level and the next one. */
    public static int toNext(int level) {
        if (level >= 30) {
            return 112 + (level - 30) * 9;
        }
        return level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
    }

    /** Points it takes to reach this level from nothing. */
    public static long toReach(int level) {
        long l = Math.clamp(level, 0, TOP_LEVEL);
        if (l <= 15) {
            return l * l + 6 * l;
        }
        if (l <= 30) {
            return (5 * l * l - 81 * l + 720) / 2;
        }
        return (9 * l * l - 325 * l + 4440) / 2;
    }

    /** @param progress share of the way to the next level, as Minecraft keeps it */
    public static long total(int level, float progress) {
        int at = Math.clamp(level, 0, TOP_LEVEL);
        return toReach(at) + Math.round(Math.clamp(progress, 0F, 1F) * (double) toNext(at));
    }

    public static int level(long total) {
        int low = 0;
        int high = TOP_LEVEL;
        while (low < high) {
            int middle = (low + high + 1) >>> 1;
            if (toReach(middle) <= total) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        return low;
    }

    /** What is left over once the level of these points is reached. */
    public static int rest(long total) {
        int level = level(total);
        return (int) Math.clamp(total - toReach(level), 0L, toNext(level) - 1L);
    }
}
