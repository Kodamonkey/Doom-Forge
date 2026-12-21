package dev.doomforge.sorcery.core;

/** Validates the aim direction a client claims against the server's own look direction. */
public final class AimCheck {
    private AimCheck() {}

    /** Angle in degrees between two unit vectors, tolerant of rounding just outside [-1, 1]. */
    static double angleDegrees(Vec a, Vec b) {
        double cos = Math.max(-1.0, Math.min(1.0, a.dot(b)));
        return Math.toDegrees(Math.acos(cos));
    }

    /**
     * The claimed aim, normalized, when it is finite, non-zero and within {@code toleranceDegrees}
     * of the server look; otherwise the server look, normalized.
     */
    public static Vec resolve(Vec claimed, Vec serverLook, double toleranceDegrees) {
        Vec look = serverLook.normalized();
        if (!claimed.isFinite()) return look;
        Vec aim = claimed.normalized();
        if (aim.equals(Vec.ZERO)) return look;
        return angleDegrees(aim, look) <= toleranceDegrees + 1e-9 ? aim : look;
    }
}
