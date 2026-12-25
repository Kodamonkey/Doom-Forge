package dev.doomforge.foe.core;

/**
 * A ring that grows along the ground and is jumped over.
 *
 * @param reach blocks from the centre to where it dies
 * @param speed blocks per tick
 */
public record WaveRing(double reach, double speed) {
    /** Feet higher than this are over it. */
    public static final double HEIGHT = 0.6;
    public static final double DEPTH = 1.6;

    /** Where its front is after so many ticks, counted from 1. */
    public double radius(int tick) {
        return Math.min(reach, tick * speed);
    }

    public boolean over(int tick) {
        return (tick - 1) * speed >= reach;
    }

    /**
     * Whether the front crosses someone during this tick.
     *
     * @param distance  from the centre, along the ground
     * @param halfWidth of whoever stands there
     * @param up        of their feet over the centre
     */
    public boolean touches(int tick, double distance, double halfWidth, double up) {
        return up < HEIGHT && up > -DEPTH
                && distance + halfWidth >= radius(tick - 1) && distance - halfWidth <= radius(tick);
    }
}
