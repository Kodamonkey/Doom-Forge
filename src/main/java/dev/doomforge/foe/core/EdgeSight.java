package dev.doomforge.foe.core;

/** Where something is as seen through a camera: on the screen, or on which side of it. */
public final class EdgeSight {
    private EdgeSight() {}

    /**
     * @param dx,dy,dz from the camera to the thing
     * @param fov      vertical field of view in degrees
     * @param aspect   width of the screen over its height
     */
    public static boolean seen(double dx, double dy, double dz, float yaw, float pitch, double fov, double aspect) {
        double y = Math.toRadians(yaw);
        double p = Math.toRadians(pitch);
        double ahead = -Math.sin(y) * Math.cos(p) * dx - Math.sin(p) * dy + Math.cos(y) * Math.cos(p) * dz;
        if (ahead <= 0) return false;
        double right = -Math.cos(y) * dx - Math.sin(y) * dz;
        double up = -Math.sin(y) * Math.sin(p) * dx + Math.cos(p) * dy + Math.cos(y) * Math.sin(p) * dz;
        double tall = Math.tan(Math.toRadians(fov / 2));
        return Math.abs(right) <= ahead * tall * aspect && Math.abs(up) <= ahead * tall;
    }

    /** Clockwise from straight ahead, in degrees from -180 to 180: 90 is the right, 180 behind. */
    public static float bearing(double dx, double dz, float yaw) {
        double y = Math.toRadians(yaw);
        double ahead = -Math.sin(y) * dx + Math.cos(y) * dz;
        double right = -Math.cos(y) * dx - Math.sin(y) * dz;
        return (float) Math.toDegrees(Math.atan2(right, ahead));
    }
}
