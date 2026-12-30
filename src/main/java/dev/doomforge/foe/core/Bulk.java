package dev.doomforge.foe.core;

/** How much of a player there is to see: the less, the further away they look. Shares are multiplied. */
public final class Bulk {
    /** Nobody sees what looks further away than this. */
    public static final double FARTHEST = 24;
    public static final double LEAST = 0.05;
    public static final double MOST = 1.2;
    /** In the fog, for whoever is not of it. */
    public static final double FOG = 0.5;
    /** For {@link #QUICK_TICKS} after a dash, a wall jump or a climb. */
    public static final double QUICK = 0.6;
    public static final int QUICK_TICKS = 10;
    /** The light of a blade that burns. */
    public static final int LIT_BLADE = 10;
    private static final double AHEAD = 35;
    private static final double SIDE = 80;
    private static final double HIGH = 35;
    private static final double OVERHEAD = 60;

    public enum Posture {
        RUNNING(1.2),
        STANDING(1),
        GLIDING(0.6),
        CROUCHING(0.5),
        /** Sliding or rolling. */
        LOW(0.4),
        HANGING(0.3);

        private final double share;

        Posture(double share) { this.share = share; }

        public double share() { return share; }
    }

    private Bulk() {}

    /** @param level of light at their head, from 0 to 15 */
    public static double light(int level) { return level >= 10 ? 1 : level >= 5 ? 0.7 : 0.4; }

    /** Inside tall grass and the like. */
    public static double plants(boolean crouching) { return crouching ? 0.3 : 0.7; }

    /** @param degrees between where it looks and where they are, on the ground */
    public static double angle(double degrees) {
        double off = Math.abs(Math.IEEEremainder(degrees, 360));
        return off <= AHEAD ? 1 : off <= SIDE ? 0.5 : 0;
    }

    /** @param degrees they are over its eyes */
    public static double height(double degrees) { return degrees > OVERHEAD ? 0 : degrees > HIGH ? 0.25 : 1; }

    /** @param cover what depends on them alone: posture, light, where they hide */
    public static double of(double cover, double angle, double height) {
        double bulk = cover * angle * height;
        return bulk == 0 ? 0 : Math.clamp(bulk, LEAST, MOST);
    }

    public static double apparent(double distance, double bulk) {
        return bulk == 0 ? Double.POSITIVE_INFINITY : distance / bulk;
    }

    /** What enemies look at, from the feet: one block hides whoever crouches behind it, and nobody else. */
    public static double chest(double tall, boolean low) { return tall * (low ? 0.5 : 0.67); }
}
