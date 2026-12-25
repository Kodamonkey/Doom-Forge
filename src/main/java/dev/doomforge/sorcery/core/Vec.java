package dev.doomforge.sorcery.core;

/** Minimal immutable 3D vector so the core needs no Minecraft types. */
public record Vec(double x, double y, double z) {
    public static final Vec ZERO = new Vec(0, 0, 0);

    public double dot(Vec o) { return x * o.x + y * o.y + z * o.z; }

    public double length() { return Math.sqrt(dot(this)); }

    public boolean isFinite() { return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z); }

    /** Unit vector, or {@link #ZERO} when the length is below 1e-6 or not finite. */
    public Vec normalized() {
        double len = length();
        if (!Double.isFinite(len) || len < 1e-6) return ZERO;
        return new Vec(x / len, y / len, z / len);
    }

    public Vec horizontal() { return new Vec(x, 0, z); }

    public Vec plus(Vec o) { return new Vec(x + o.x, y + o.y, z + o.z); }

    public Vec subtract(Vec o) { return new Vec(x - o.x, y - o.y, z - o.z); }

    public Vec scale(double k) { return new Vec(x * k, y * k, z * k); }
}
