package dev.doomforge.mobility.core;

/** The jump right after a ground dash, which keeps more of its speed. */
public final class DashJump {
    private DashJump() {}

    /**
     * Horizontal velocity of the jump: what Minecraft gave it, or the speed a dash ends with if that is more, times
     * the factor. Standing still it goes where the dash went.
     */
    public static Dir launch(double vx, double vz, Dir dash, double exitSpeed, double factor) {
        double speed = Math.hypot(vx, vz);
        double target = Math.max(speed, exitSpeed) * factor;
        if (speed < DashMath.EPSILON) return new Dir(dash.x() * target, dash.z() * target);
        return new Dir(vx / speed * target, vz / speed * target);
    }
}
