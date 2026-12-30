package dev.doomforge.place.core;

/** Blocks of a dimension, both corners included. */
public record Box(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    public boolean meets(Box other) {
        return minX <= other.maxX && maxX >= other.minX && minY <= other.maxY && maxY >= other.minY && minZ <= other.maxZ
                && maxZ >= other.minZ;
    }

    /** What both have. Only of two that {@link #meets meet}. */
    public Box shared(Box other) {
        return new Box(Math.max(minX, other.minX), Math.max(minY, other.minY), Math.max(minZ, other.minZ),
                Math.min(maxX, other.maxX), Math.min(maxY, other.maxY), Math.min(maxZ, other.maxZ));
    }

    /** Over it, under it or in it. */
    public boolean column(double x, double z) {
        return x >= minX && x < maxX + 1 && z >= minZ && z < maxZ + 1;
    }
}
