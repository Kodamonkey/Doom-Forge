package dev.doomforge.grave.core;

/**
 * Where the round map goes on the screen, clear of the middle (boss bars above, hotbar below) and of the
 * rows of effect icons. In interface points; {@code x} and {@code y} are the centre.
 */
public record MapLayout(double x, double y, double radius) {
    /** From the edge of the screen to the terrain: the frame lives in it. */
    static final int MARGIN = 8;
    /** Half of a boss bar, and air. */
    static final int BOSS_BAR = 91 + 10;
    /** Half of the hotbar with the off hand beside it, and air. */
    static final int HOTBAR = 91 + 29 + 10;
    /** One row of vanilla effect icons. */
    static final int EFFECT_ROW = 26;
    static final int SMALLEST = 40;

    /** @param width the one asked for; it gets smaller where it would not fit */
    public static MapLayout of(int screenWidth, int screenHeight, MapCorner corner, double width) {
        double free = screenWidth / 2.0 - (corner.top ? BOSS_BAR : HOTBAR) - MARGIN;
        double size = Math.max(SMALLEST, Math.min(width, Math.min(free, screenHeight * 0.55)));
        double radius = size / 2;
        double x = corner.right ? screenWidth - MARGIN - radius : MARGIN + radius;
        double y = corner.top ? MARGIN + radius : screenHeight - MARGIN - radius;
        return new MapLayout(x, y, radius);
    }

    /**
     * Half the width of the widest thing centred at {@code centre} that does not run under the map or its frame,
     * between those two heights. Infinite if the map is not at those heights.
     */
    public double besides(double centre, double top, double bottom) {
        double edge = radius + MARGIN;
        return bottom <= y - edge || top >= y + edge ? Double.POSITIVE_INFINITY : Math.max(0, Math.abs(x - centre) - edge);
    }

    /** Clear of the effect icons while they come and go. {@code rows} may be in between. */
    public MapLayout lowered(double rows, MapCorner corner) {
        return corner.top && corner.right ? new MapLayout(x, y + rows * EFFECT_ROW, radius) : this;
    }
}
