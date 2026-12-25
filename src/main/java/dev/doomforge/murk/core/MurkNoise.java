package dev.doomforge.murk.core;

/**
 * Smooth noise over a plane, from about -1 to 1. Only sums and products, so that two machines never
 * differ: {@code Math.sin} may.
 */
final class MurkNoise {
    private static final double A = 0.9238795325112867;
    private static final double B = 0.3826834323650898;
    /** Sixteen would be no better: eight directions that match no axis leave no visible grid. */
    private static final double[] GX = {A, B, -B, -A, -A, -B, B, A};
    private static final double[] GZ = {B, A, A, B, -B, -A, -A, -B};
    /** Gradient noise in two dimensions stays within half the square root of two. */
    private static final double SCALE = 1.4142135623730951;

    private final long seed;

    MurkNoise(long seed) {
        this.seed = seed;
    }

    double at(double x, double z) {
        long ix = (long) Math.floor(x);
        long iz = (long) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double u = fade(fx);
        double v = fade(fz);
        double near = mix(u, corner(ix, iz, fx, fz), corner(ix + 1, iz, fx - 1, fz));
        double far = mix(u, corner(ix, iz + 1, fx, fz - 1), corner(ix + 1, iz + 1, fx - 1, fz - 1));
        return mix(v, near, far) * SCALE;
    }

    private double corner(long ix, long iz, double dx, double dz) {
        int g = (int) (scramble(seed ^ scramble(ix * 0x9E3779B97F4A7C15L ^ scramble(iz))) >>> 61);
        return GX[g] * dx + GZ[g] * dz;
    }

    static long scramble(long v) {
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        return v ^ (v >>> 31);
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double mix(double t, double a, double b) {
        return a + t * (b - a);
    }
}
