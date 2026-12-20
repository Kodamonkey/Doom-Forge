package dev.doomforge.mobility.core;

/** A 2D vector on the horizontal (XZ) plane. */
public record Dir(double x, double z) {
    public static final Dir ZERO = new Dir(0, 0);

    public boolean isZero() {
        return x == 0 && z == 0;
    }
}
