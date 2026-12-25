package dev.doomforge.grave.core;

/**
 * Where a mark goes on the round map, from its centre: x to the east, y to the south.
 *
 * @param outside it is farther than the map reaches and sticks to the edge
 */
public record MapPin(double x, double y, boolean outside) {
    /**
     * @param east   blocks from the player to the mark
     * @param south  the same
     * @param reach  blocks from the centre of the map to its edge
     * @param radius points from the centre of the map to its edge
     * @param inset  points kept between the edge and the middle of a mark
     */
    public static MapPin of(double east, double south, double reach, double radius, double inset) {
        double scale = radius / reach;
        double x = east * scale;
        double y = south * scale;
        double far = Math.sqrt(x * x + y * y);
        double most = radius - inset;
        if (far <= most) {
            return new MapPin(x, y, false);
        }
        return new MapPin(x * most / far, y * most / far, far > radius);
    }

    /** Which way out, in radians: 0 is east and it turns clockwise, as the screen does. */
    public double angle() {
        return Math.atan2(y, x);
    }
}
