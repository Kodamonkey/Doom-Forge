package dev.doomforge.grave.core;

/** The colour of one column of the map. Everything as 0xRRGGBB. */
public final class MapShade {
    public static final int UNKNOWN = 0x14131A;
    private static final int WATER = 0x35628C;
    private static final int DEEP_WATER = 0x1B3558;
    private static final int LAVA = 0xE0661C;
    private static final int MURK = 0x7A55A8;
    private static final int GOLDEN_MURK = 0xD9A640;
    private static final int DEEP = 8;
    private static final double SLOPE = 0.11;
    private static final int STEEPEST = 3;
    /** The game's map colours are as bright as paper: these take them down to this mod's light. */
    private static final double LIGHT = 0.82;
    private static final double GREY = 0.18;

    private MapShade() {
    }

    /** Ground lit from the north-west: what rises towards it is bright and what falls away is dark. */
    public static int land(int color, int height, int north, int west) {
        int rise = Math.clamp(height - north, -STEEPEST, STEEPEST) + Math.clamp(height - west, -STEEPEST, STEEPEST);
        double light = LIGHT * (1 + SLOPE * rise / 2);
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        double grey = 0.3 * r + 0.59 * g + 0.11 * b;
        return pack((r + (grey - r) * GREY) * light, (g + (grey - g) * GREY) * light, (b + (grey - b) * GREY) * light);
    }

    /** @param depth blocks of water under the surface */
    public static int water(int depth) {
        return mix(WATER, DEEP_WATER, Math.clamp((depth - 1) / (double) DEEP, 0, 1));
    }

    public static int lava() {
        return LAVA;
    }

    /** @param thickness from 0 to 1 */
    public static int murk(int color, double thickness, boolean golden) {
        if (!(thickness > 0)) {
            return color;
        }
        // Seen from the first wisp, and never so thick that the ground under it is lost.
        return mix(color, golden ? GOLDEN_MURK : MURK, 0.25 + 0.45 * Math.min(1, thickness));
    }

    private static int mix(int from, int to, double share) {
        return pack((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * share,
                (from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * share,
                (from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * share);
    }

    private static int pack(double r, double g, double b) {
        return (int) Math.clamp(r, 0, 255) << 16 | (int) Math.clamp(g, 0, 255) << 8 | (int) Math.clamp(b, 0, 255);
    }
}
