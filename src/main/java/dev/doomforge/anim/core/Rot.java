package dev.doomforge.anim.core;

/**
 * A turn, as a 3x3 matrix (rows a, b, c). Built from angles in the order Minecraft's model parts use:
 * first about x, then y, then z.
 */
public record Rot(double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz) {
    /** Beyond this sine of the y angle, x and z turn about the same axis. */
    private static final double LOCKED = 0.9999999;

    public static Rot ofRadians(double x, double y, double z) {
        double sx = Math.sin(x), cosX = Math.cos(x);
        double sy = Math.sin(y), cosY = Math.cos(y);
        double sz = Math.sin(z), cosZ = Math.cos(z);
        return new Rot(cosY * cosZ, sx * sy * cosZ - cosX * sz, cosX * sy * cosZ + sx * sz,
                cosY * sz, sx * sy * sz + cosX * cosZ, cosX * sy * sz - sx * cosZ,
                -sy, sx * cosY, cosX * cosY);
    }

    public static Rot ofDegrees(double x, double y, double z) {
        return ofRadians(Math.toRadians(x), Math.toRadians(y), Math.toRadians(z));
    }

    public double[] apply(double x, double y, double z) {
        return new double[] {ax * x + ay * y + az * z, bx * x + by * y + bz * z, cx * x + cy * y + cz * z};
    }

    /** This turn after {@code first}: how a part hanging from a turned one ends up. */
    public Rot times(Rot first) {
        double[] x = apply(first.ax, first.bx, first.cx);
        double[] y = apply(first.ay, first.by, first.cy);
        double[] z = apply(first.az, first.bz, first.cz);
        return new Rot(x[0], y[0], z[0], x[1], y[1], z[1], x[2], y[2], z[2]);
    }

    /** The x, y and z angles, in radians, that make this turn. */
    public float[] angles() {
        double sinY = Math.clamp(-cx, -1.0, 1.0);
        if (Math.abs(sinY) > LOCKED) {
            return new float[] {(float) Math.atan2(-bz, by), (float) Math.asin(sinY), 0f};
        }
        return new float[] {(float) Math.atan2(cy, cz), (float) Math.asin(sinY), (float) Math.atan2(bx, ax)};
    }
}
