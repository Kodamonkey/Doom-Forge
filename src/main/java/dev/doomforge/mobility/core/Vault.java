package dev.doomforge.mobility.core;

import dev.doomforge.mobility.core.Solids.Solid;
import java.util.List;

/**
 * Something low in the way of somebody who runs, that they go over without stopping.
 *
 * @param top  the height of its top
 * @param near from the body to it, on their way
 * @param past from where they start to where nothing of it is under them
 * @param over they come down behind it, and not on it
 */
public record Vault(double top, double near, double past, boolean over) {
    public static final int TICKS = 8;
    public static final double SPEED = 0.34;
    /** Any lower is a step, for Minecraft too. */
    private static final double LOWEST = 0.6;
    private static final double HIGHEST = 1.5;
    private static final double REACH = 1.2;
    private static final double DEEPEST = 1;
    /** How far onto a deep one they get, so that much has to be free. */
    private static final double LANDING = 1.1;
    /** Most they come down behind it, from where they started. */
    private static final double DROP = 3;
    private static final double MARGIN = 0.05;
    private static final double FASTEST = 0.5;
    private static final double GRAIN = 0.05;

    /**
     * @param way where they run, of length 1
     * @return null if there is nothing to go over, or no room to do it
     */
    public static Vault look(Solids blocks, double x, double y, double z, Dir way) {
        double far = REACH + DEEPEST + Body.HALF * 4;
        List<Solid> all = blocks.in(Math.min(x, x + way.x() * far) - Body.HALF, y - DROP - 0.1,
                Math.min(z, z + way.z() * far) - Body.HALF, Math.max(x, x + way.x() * far) + Body.HALF, y + HIGHEST + Body.HEIGHT + 0.1,
                Math.max(z, z + way.z() * far) + Body.HALF);
        double near = 0;
        while (Body.fits(all, x + way.x() * (near + GRAIN), y + LOWEST, y + Body.HEIGHT, z + way.z() * (near + GRAIN))) {
            near += GRAIN;
            if (near > REACH) return null;
        }
        double top = top(all, x + way.x() * (near + GRAIN), y, z + way.z() * (near + GRAIN));
        if (top - y > HIGHEST + Body.HAIR || !Body.fits(all, x, y, top + Body.HEIGHT, z)) return null;
        double width = Body.HALF * 2 * (Math.abs(way.x()) + Math.abs(way.z())); // On a slant the corners go first and last.
        for (double in = GRAIN; in <= DEEPEST + width + GRAIN; in += GRAIN) {
            double ax = x + way.x() * (near + in);
            double az = z + way.z() * (near + in);
            if (!Body.fits(all, ax, top, az)) return in > LANDING ? new Vault(top, near, near + in, false) : null;
            if (Body.fits(all, ax, y + LOWEST, az)) {
                return Body.fits(all, ax, y - DROP - GRAIN, y + LOWEST, az) ? null : new Vault(top, near, near + in, true);
            }
        }
        return new Vault(top, near, near + LANDING, false);
    }

    private static double top(List<Solid> all, double x, double y, double z) {
        double top = y + LOWEST;
        for (int i = 0; i < 4; i++) {
            double higher = top;
            for (Solid solid : all) {
                if (Body.meets(solid, x, top, y + Body.HEIGHT, z)) higher = Math.max(higher, solid.y1());
            }
            if (higher == top) break;
            top = higher;
        }
        return top;
    }

    /**
     * What to go up in this tick, before going ahead.
     *
     * @param gone how far they have got since they started
     * @return NaN once there is nothing under them: they fall
     */
    public double rise(double y, double gone) {
        if (gone >= past) return Double.NaN;
        double left = top + MARGIN - y;
        if (left <= 1e-6) return over || gone < near + Body.HALF * 2 ? 0 : Double.NaN;
        int ticks = (int) Math.floor(Math.max(0, near - gone) / SPEED) + 1;
        return Math.min(FASTEST, left / ticks);
    }
}
