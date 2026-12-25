package dev.doomforge.mobility.core;

/** Where the camera behind the shoulder goes. Distances in blocks. */
public final class Shoulder {
    /** Kept between the camera and a wall; Minecraft's own camera looks for walls 0.1 around itself. */
    public static final double MARGIN = 0.2;
    /** The way back from the shoulder may be this much shorter than from the middle before it counts as blocked. */
    private static final double SLACK = 0.5;
    private static final double SPEED = 0.35;

    private Shoulder() {}

    /** The offset wanted: none if a wall is beside the player, or cuts the way back only on that side. */
    public static double wanted(double offset, double freeAside, double freeBackAside, double freeBackMiddle) {
        boolean blocked = freeAside < Math.abs(offset) + MARGIN || freeBackAside < freeBackMiddle - SLACK;
        return blocked ? 0 : offset;
    }

    /** One tick on the way there. */
    public static double step(double now, double wanted) {
        double next = now + (wanted - now) * SPEED;
        return Math.abs(wanted - next) < 0.01 ? wanted : next;
    }

    /** Never into a wall, not even while it is still on its way back to the middle. */
    public static double clamp(double offset, double freeAside) {
        double most = Math.max(0, freeAside - MARGIN);
        return Math.clamp(offset, -most, most);
    }
}
