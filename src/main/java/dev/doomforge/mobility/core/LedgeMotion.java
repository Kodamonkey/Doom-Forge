package dev.doomforge.mobility.core;

/** How the body moves on an edge: to its place, along it and over it. All of it in blocks per tick. */
public final class LedgeMotion {
    public static final int GRAB_TICKS = 2;
    /** The key held for this long from the press goes on up; any shorter only hangs. */
    public static final int HOLD_TICKS = 4;
    static final int RISE_TICKS = 5;
    private static final double AHEAD = 0.28;
    private static final int AHEAD_TICKS = 3;
    public static final int CLIMB_TICKS = RISE_TICKS + AHEAD_TICKS;
    /** The feet of whoever hangs are this far under the edge. */
    public static final double HANG_BELOW = 1.58;
    /** Between the body and the wall. */
    static final double GAP = 0.02;
    public static final double SIDLE = 0.08;
    /** What the feet clear the edge by. */
    private static final double CLEAR = 0.005;
    /** So that Minecraft sees the floor under them at the end. */
    private static final double SETTLE = -0.08;

    private LedgeMotion() {}

    public record Step(double x, double y, double z) {}

    /**
     * @param age    ticks since the hands took it
     * @param across where the body is on the axis of the wall
     * @param side   to the right 1, to the left -1, as seen by somebody who faces the wall
     */
    public static Step hang(Ledge ledge, int age, double y, double across, int side) {
        int left = Math.max(1, GRAB_TICKS - age);
        double up = (ledge.top() - HANG_BELOW - y) / left;
        double to = (ledge.before(GAP) - across) / left;
        double along = age < GRAB_TICKS ? 0 : side * SIDLE;
        Dir right = right(ledge.wall());
        return ledge.alongX() ? new Step(along * right.x(), up, to) : new Step(to, up, along * right.z());
    }

    /** The right hand of somebody who faces this wall. */
    public static Dir right(Wall wall) { return new Dir(wall.nz(), -wall.nx()); }

    /** First up and then ahead: Minecraft sends back whoever goes through the corner. */
    public static Step climb(Ledge ledge, int age, double y) {
        double left = ledge.top() + CLEAR - y;
        if (age < RISE_TICKS || left > CLEAR + 1e-6) {
            return new Step(0, Math.max(0, left / Math.max(1, RISE_TICKS - age)), 0);
        }
        // Down only at the last: before that the body is not over the edge yet.
        double down = age >= CLIMB_TICKS - 1 ? SETTLE : 0;
        return new Step(-ledge.wall().nx() * AHEAD, down, -ledge.wall().nz() * AHEAD);
    }

    /** What is left of the speed up there. */
    public static Dir leaves(Wall wall) { return new Dir(-wall.nx() * AHEAD, -wall.nz() * AHEAD); }
}
