package dev.doomforge.rival.core;

/** How whoever turns slowly gets to a place: at full speed it would go round and round one that is near and behind it. */
public final class Turning {
    /** Degrees off where it looks that a body walks without turning first: sideways. */
    public static final double SIDEWAYS = 90;

    private Turning() {}

    /**
     * The share of its speed at which it goes, so that the place is not inside the circle that its feet draw while it
     * turns: 1 unless it is near and well behind it.
     *
     * @param off      degrees between where it looks and the place
     * @param distance blocks to the place
     * @param speed    blocks per tick
     * @param turn     degrees that it turns in a tick; from 180 on, at once
     */
    public static double share(double off, double distance, double speed, double turn) {
        double astray = Math.min(90, Math.abs(off) - SIDEWAYS);
        if (astray <= 0 || speed <= 0 || turn >= 180) return 1;
        return Math.min(1, distance * Math.toRadians(turn) / (2 * speed * Math.sin(Math.toRadians(astray))));
    }
}
