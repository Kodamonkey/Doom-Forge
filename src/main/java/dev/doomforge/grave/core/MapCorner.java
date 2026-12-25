package dev.doomforge.grave.core;

public enum MapCorner {
    TOP_RIGHT(true, true),
    TOP_LEFT(true, false),
    BOTTOM_RIGHT(false, true),
    BOTTOM_LEFT(false, false);

    final boolean top;
    final boolean right;

    MapCorner(boolean top, boolean right) {
        this.top = top;
        this.right = right;
    }
}
