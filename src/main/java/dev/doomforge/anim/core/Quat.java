package dev.doomforge.anim.core;

/**
 * A turn as a unit quaternion, for going from one to another by the shortest way. Angles as in {@link Rot}. The same turn
 * has two of them, one for each way round to it: {@link #along} goes by the one that this is.
 */
public record Quat(double w, double x, double y, double z) {
    public static final Quat NONE = new Quat(1, 0, 0, 0);

    /** First about x, then y, then z, in radians, as Minecraft's model parts turn. */
    public static Quat ofRadians(double x, double y, double z) {
        return about(0, 0, 1, z).times(about(0, 1, 0, y)).times(about(1, 0, 0, x));
    }

    public static Quat of(PartPose p) {
        return ofRadians(Math.toRadians(p.rotX()), Math.toRadians(p.rotY()), Math.toRadians(p.rotZ()));
    }

    /** The turn that takes the three axes to these, each at a right angle to the others. */
    static Quat of(double[] x, double[] y, double[] z) {
        float[] a = new Rot(x[0], y[0], z[0], x[1], y[1], z[1], x[2], y[2], z[2]).angles();
        return ofRadians(a[0], a[1], a[2]);
    }

    private static Quat about(double x, double y, double z, double angle) {
        double sin = Math.sin(angle / 2);
        return new Quat(Math.cos(angle / 2), x * sin, y * sin, z * sin);
    }

    /** The turn about this line by as many degrees as it is long. */
    static Quat turning(double x, double y, double z) {
        double length = Math.sqrt(x * x + y * y + z * z);
        return length < 1e-12 ? NONE : about(x / length, y / length, z / length, Math.toRadians(length));
    }

    /** What {@link #turning} takes to make this turn, by the way round that this is: up to a whole turn. */
    private double[] turned() {
        double sin = Math.sqrt(x * x + y * y + z * z);
        if (sin < 1e-12) return new double[3];
        double degrees = Math.toDegrees(2 * Math.atan2(sin, w));
        return new double[] {x / sin * degrees, y / sin * degrees, z / sin * degrees};
    }

    /** The same by the shortest way. */
    double[] shortest() { return near(NONE).turned(); }

    /** The same turn, by the way round that is closer to the one of {@code other}. */
    Quat near(Quat other) { return isOther(other) ? other() : this; }

    /** This one and {@code q} go round by different sides. */
    boolean isOther(Quat q) { return w * q.w + x * q.x + y * q.y + z * q.z < 0; }

    /** The same turn, by the other way round. */
    Quat other() { return new Quat(-w, -x, -y, -z); }

    /** This turn after {@code first}. */
    public Quat times(Quat first) {
        return new Quat(w * first.w - x * first.x - y * first.y - z * first.z,
                w * first.x + x * first.w + y * first.z - z * first.y,
                w * first.y - x * first.z + y * first.w + z * first.x,
                w * first.z + x * first.y - y * first.x + z * first.w);
    }

    public Quat back() { return new Quat(w, -x, -y, -z); }

    /** Some share of the shortest way to {@code to}. */
    public Quat towards(Quat to, double share) { return along(to.near(this), share); }

    /** Some share of the way to {@code to} that goes round by the side that it says. */
    Quat along(Quat to, double share) {
        if (share <= 0) return this;
        if (share >= 1) return to;
        double[] way = to.times(back()).turned();
        return turning(way[0] * share, way[1] * share, way[2] * share).times(this);
    }

    /** Degrees of the shortest turn that takes one to the other. */
    public double from(Quat other) {
        double[] way = times(other.back()).shortest();
        return Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]);
    }

    /** The same turn in a mirror, for the opposite side of the body. */
    Quat mirrored() { return new Quat(w, x, -y, -z); }

    double[] apply(double x, double y, double z) { return rot().apply(x, y, z); }

    /** The x, y and z angles, in radians: {@link Rot#angles}. */
    public float[] angles() { return rot().angles(); }

    Rot rot() {
        return new Rot(1 - 2 * (y * y + z * z), 2 * (x * y - w * z), 2 * (x * z + w * y),
                2 * (x * y + w * z), 1 - 2 * (x * x + z * z), 2 * (y * z - w * x),
                2 * (x * z - w * y), 2 * (y * z + w * x), 1 - 2 * (x * x + y * y));
    }
}
