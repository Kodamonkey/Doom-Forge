package dev.doomforge.foe.core;

/**
 * How the attacker flies while its blow is active.
 *
 * @param speed blocks per tick: the most a leap starts with, or what a charge keeps
 * @param up    upwards speed at the start; 0 for a charge along the ground
 */
public record Lunge(double speed, double up) {
    public static final Lunge NONE = new Lunge(0, 0);
    /** Blocks a leap covers for each block per tick it starts with: the ground slows its first tick. */
    private static final double CARRY = 4.7;
    private static final double LEAST = 0.3;

    public boolean leaps() { return up > 0; }

    public boolean charges() { return up <= 0 && speed > 0; }

    /** Speed to start a leap with so that it comes down where the target stood. */
    public double leapSpeed(double distance) { return Math.clamp(distance / CARRY, Math.min(LEAST, speed), speed); }
}
