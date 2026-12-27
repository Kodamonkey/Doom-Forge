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
    /** With less than this part of a step left, what it touches is in front of it and not beside it: some thirty degrees. */
    private static final double SCRAPES = 0.85;
    /** The same angle, seen from the wall. */
    private static final double HEAD_ON = 0.53;

    public boolean leaps() { return up > 0; }

    public boolean charges() { return up <= 0 && speed > 0; }

    /** Whether what it touches ends a charge, given how far it went in a tick and how far it meant to. */
    public static boolean stops(double went, double meant) { return went < meant * SCRAPES; }

    /** The same for a wall made of steps, that catches each of them: {@code into} is how much of the way goes against it. */
    public static boolean headOn(double into) { return into > HEAD_ON; }

    /** Speed to start a leap with so that it comes down where the target stood. */
    public double leapSpeed(double distance) { return Math.clamp(distance / CARRY, Math.min(LEAST, speed), speed); }
}
