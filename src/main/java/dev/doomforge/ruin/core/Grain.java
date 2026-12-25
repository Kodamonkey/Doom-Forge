package dev.doomforge.ruin.core;

/** Smooth noise from 0 to 1, a new one for each seed: where time bit harder. */
final class Grain {
    private final long seed;

    Grain(long seed) {
        this.seed = seed;
    }

    double at(double x, double y, double z) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int z0 = (int) Math.floor(z);
        double fx = smooth(x - x0);
        double fy = smooth(y - y0);
        double fz = smooth(z - z0);
        double low = plane(x0, y0, z0, fx, fz);
        return low + (plane(x0, y0 + 1, z0, fx, fz) - low) * fy;
    }

    private double plane(int x, int y, int z, double fx, double fz) {
        double near = dot(x, y, z) + (dot(x + 1, y, z) - dot(x, y, z)) * fx;
        double far = dot(x, y, z + 1) + (dot(x + 1, y, z + 1) - dot(x, y, z + 1)) * fx;
        return near + (far - near) * fz;
    }

    /** Its own value for each cell, from 0 to 1. */
    double dot(int x, int y, int z) {
        long h = seed + x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1.0p-53;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }
}
