package dev.doomforge.rival.core;

/**
 * The body of a kind of rival.
 *
 * @param speed blocks per second while it measures its opponent
 * @param rush  blocks per second while it goes in to strike
 */
public record RivalBody(double health, double armor, double speed, double rush) {
    /** Blocks per second of whoever will not be kept away. A player runs at 6.7. */
    public static final double CHASE = 7.5;
}
