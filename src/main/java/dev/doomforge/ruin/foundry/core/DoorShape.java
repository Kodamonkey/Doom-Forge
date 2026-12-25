package dev.doomforge.ruin.foundry.core;

/** Size of the great door, in blocks, and how it goes up. */
public final class DoorShape {
    public static final int WIDTH = 5;
    public static final int HEIGHT = 6;
    /** The seals burn whole for a moment before anything moves. */
    public static final int WAIT = 25;
    public static final int RISE = 70;

    private DoorShape() {
    }

    /** Blocks it has gone up so many ticks after its last seal was lit. It starts slowly: it weighs. */
    public static double lift(double ticks) {
        double t = Math.min(1, Math.max(0, (ticks - WAIT) / RISE));
        return HEIGHT * t * t * (3 - 2 * t);
    }

    /** Whether one already fits through that row, counted from the floor. */
    public static boolean free(int row, double ticks) {
        return lift(ticks) >= row + 1 - 1e-6;
    }

    public static boolean done(double ticks) {
        return ticks >= WAIT + RISE;
    }
}
