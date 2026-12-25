package dev.doomforge.rival.core;

import java.util.List;

/**
 * The rain of slag: balls that come down one after another, each where its victim stood when it was thrown. Whoever
 * keeps walking is never under one.
 */
public final class GormRain {
    public static final double RADIUS = 1.7;
    /** From the mark on the floor to the ball. */
    public static final int FALL = 30;
    public static final int APART = 9;
    /** How long the embers stay. */
    public static final int EMBERS = 60;
    /** Between the middles of two marks: there is always a way through. */
    public static final double SPACING = RADIUS * 2 + 1.4;
    private static final int TRIES = 12;

    private GormRain() {}

    public static int balls(boolean loose) { return loose ? 7 : 5; }

    /** Ticks from the first throw to the last ball that comes down. */
    public static int lasts(boolean loose) { return (balls(loose) - 1) * APART + FALL; }

    /**
     * Where the next one goes: on its victim, or beside them if that floor is taken already.
     *
     * @param x,z    of the victim, from the middle of the hall
     * @param wayX,wayZ where they are walking to, or zero: that way is left free
     * @param taken  middles of the marks that are still there, as {@code x, z}
     * @param ground null out in the open
     * @return {@code x, z}, or null if there is no room for another
     */
    public static double[] next(double x, double z, double wayX, double wayZ, List<double[]> taken, GormGround ground, Chance chance) {
        double[] at = {x, z};
        for (int i = 0; i < TRIES; i++) {
            if ((at[0] - x) * wayX + (at[1] - z) * wayZ <= 0 && fits(at, taken, ground)) return at;
            double turn = chance.next() * 2 * Math.PI;
            double far = 2.5 + chance.next() * 4;
            at = new double[] {x + Math.sin(turn) * far, z + Math.cos(turn) * far};
        }
        return null;
    }

    private static boolean fits(double[] at, List<double[]> taken, GormGround ground) {
        return (ground == null || ground.holds(at[0], at[1], 0))
                && taken.stream().allMatch(o -> Math.hypot(o[0] - at[0], o[1] - at[1]) >= SPACING);
    }
}
