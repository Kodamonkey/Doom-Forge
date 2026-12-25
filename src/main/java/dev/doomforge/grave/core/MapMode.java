package dev.doomforge.grave.core;

/** How the map shows. The key goes around them in this order. */
public enum MapMode {
    NORMAL(64, 1.0),
    BIG(96, 2.0),
    OFF(0, 0);

    /** Blocks from the centre to the edge. */
    public final int radius;
    /** Times the width of the normal one. */
    public final double scale;

    MapMode(int radius, double scale) {
        this.radius = radius;
        this.scale = scale;
    }

    public MapMode next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
