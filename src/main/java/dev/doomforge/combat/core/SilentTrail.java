package dev.doomforge.combat.core;

/** After a silent kill, the next one from further away, up to three in all. One per player and per side. */
public final class SilentTrail {
    /** Ticks for the next click. */
    static final int WINDOW = 40;
    static final int DEATHS = 3;
    /** Along the floor. */
    public static final double REACH = 7;
    private static final double UP = 3;
    private static final double DOWN = 8;
    private static final double SPEED = 1.1;
    /** The flight ends this far from the body. */
    public static final double KEPT = 0.9;
    /** Full width of where it looks for somebody, in degrees. */
    public static final double ARC = 60;
    /** What it costs in a fight. */
    public static final float COST = 1.5f;
    /** Being seen by somebody so many ticks after a death is worth a full streak. */
    private static final int LATELY = 600;
    private static final int WINDUP = 4;
    private static final long LONG_AGO = Long.MIN_VALUE / 2;

    private int deaths;
    private long openAt = LONG_AGO;
    private long diedAt = LONG_AGO;

    static boolean reaches(double away, double rise, double slack) {
        return away <= REACH + slack && rise <= UP + slack && rise >= -DOWN - slack;
    }

    /** @param slack ticks that this side may count more than the player's own; 0 there */
    public boolean open(long now, int slack) { return deaths > 0 && deaths < DEATHS && now - openAt <= WINDOW + slack; }

    /** A strike of it begins: it was in time, however long it takes to get there. */
    public void flies(long now) { openAt = now; }

    /**
     * On the server: somebody has died in silence.
     *
     * @return which death of this trail it is, from 1 to 3
     */
    public int killed(long now) {
        deaths = open(now, 0) ? deaths + 1 : 1;
        openAt = now;
        diedAt = now;
        return deaths;
    }

    /** On the player's own side: the server says which one that was. */
    public void told(int death, long now) {
        deaths = death;
        openAt = now;
        diedAt = now;
    }

    boolean lately(long now) { return now - diedAt <= LATELY; }

    /** Somebody has found the player out. Whether it is worth the full streak: once for each death. */
    public boolean seen(long now) {
        boolean lately = lately(now);
        diedAt = LONG_AGO;
        return lately;
    }

    /** From the click to the contact, for somebody this far away in a straight line. */
    public static int ticks(double away) { return Math.max(WINDUP, (int) Math.ceil((away - KEPT) / SPEED - 1e-6)); }

    /**
     * How much of the climb or of the drop is done by then: up first and down last, or the edge of what either stands on
     * would be in the way.
     *
     * @param gone share of the flight, from 0 to 1
     */
    public static double height(double rise, double gone) {
        return rise > 0 ? Math.min(1, 2 * gone) : Math.clamp((gone - 0.3) / 0.7, 0, 1);
    }
}
