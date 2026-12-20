package dev.doomforge.mobility.core;

/** Direction math for the air dash. */
public final class DashMath {
    /** Vectors shorter than this count as "no direction". */
    static final double EPSILON = 1.0e-6;

    private DashMath() {}

    /** Unit vector on the XZ plane. yaw 0 looks toward +Z; strafe > 0 is left. No input means forward. */
    public static Dir direction(float yawDegrees, float forward, float strafe) {
        if (forward == 0f && strafe == 0f) {
            forward = 1f;
            strafe = 0f;
        }
        double yaw = Math.toRadians(yawDegrees);
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double x = -sin * forward + cos * strafe;
        double z = cos * forward + sin * strafe;
        double len = Math.hypot(x, z);
        if (len < EPSILON) return Dir.ZERO;
        return new Dir(x / len, z / len);
    }

    /** Normalized copy; ZERO for NaN, infinite or near-zero input. */
    public static Dir sanitize(float x, float z) {
        if (!Float.isFinite(x) || !Float.isFinite(z)) return Dir.ZERO;
        double len = Math.hypot(x, z);
        if (len < EPSILON) return Dir.ZERO;
        return new Dir(x / len, z / len);
    }

    /** Scales (vx, vz) down so its length is at most max. */
    public static Dir clampHorizontal(double vx, double vz, double max) {
        double len = Math.hypot(vx, vz);
        if (len <= max || len == 0) return new Dir(vx, vz);
        double k = max / len;
        return new Dir(vx * k, vz * k);
    }
}
