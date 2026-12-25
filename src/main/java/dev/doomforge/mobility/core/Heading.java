package dev.doomforge.mobility.core;

/** Where a dash goes, seen by who makes it. */
public enum Heading {
    FORWARD, BACK, LEFT, RIGHT;

    /** The nearest one; a diagonal counts as forward or back. */
    public static Heading of(float yawDegrees, Dir dir) {
        Dir ahead = DashMath.direction(yawDegrees, 1, 0);
        double forward = dir.x() * ahead.x() + dir.z() * ahead.z();
        double left = dir.x() * ahead.z() - dir.z() * ahead.x();
        if (Math.abs(left) > Math.abs(forward) + DashMath.EPSILON) {
            return left > 0 ? LEFT : RIGHT;
        }
        return forward < 0 ? BACK : FORWARD;
    }
}
