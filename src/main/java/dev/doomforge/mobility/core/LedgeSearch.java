package dev.doomforge.mobility.core;

import dev.doomforge.mobility.core.Solids.Solid;
import java.util.List;

/** Finds the edge that somebody in the air would hang from. */
public final class LedgeSearch {
    /** How far an edge is above the feet. */
    static final double LOWEST = 1.4;
    static final double HIGHEST = 1.9;
    /** From the body to the wall. */
    static final double REACH = 0.45;
    /** The server looks this much further, in blocks: there the player may be a tick or two behind. */
    public static final double SLACK = 0.5;
    /** Of the way they push and the way into the wall: 60 degrees. */
    private static final double TOWARDS = 0.5 - 1e-9;
    /** The top is at least this deep. */
    private static final double DEEP = 0.5;
    private static final double[] DEPTHS = {0.05, DEEP / 2, DEEP - 0.02};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private LedgeSearch() {}

    /**
     * @param dy    what they are about to go up or down in this tick: all of that way counts
     * @param wish  where they push, or look if they push nowhere
     * @param slack 0 on the player's own side
     * @param left  the edge they have just left, or null: any other goes before it
     * @return null if there is none
     */
    public static Ledge find(Solids blocks, double x, double y, double z, double dy, Dir wish, double slack, Ledge left) {
        double low = y + Math.min(0, dy) + LOWEST - slack;
        double high = y + Math.max(0, dy) + HIGHEST + slack;
        double reach = Body.HALF + REACH + slack;
        double around = reach + Body.HALF * 2 + 0.1;
        List<Solid> solids = blocks.in(x - around, low - LedgeMotion.HANG_BELOW - 0.1, z - around, x + around, high + Body.HEIGHT + 0.1,
                z + around);
        Ledge best = null;
        double most = 0;
        for (int[] side : SIDES) {
            double towards = side[0] * wish.x() + side[1] * wish.z();
            if (towards < TOWARDS) continue;
            for (Solid solid : solids) {
                if (!solid.firm() || solid.y1() < low || solid.y1() > high) continue;
                Ledge ledge = edge(solids, solid, side[0], side[1], x, z, reach);
                if (ledge != null && better(ledge, towards, best, most, left)) {
                    best = ledge;
                    most = towards;
                }
            }
        }
        return best;
    }

    /** Whether somebody who hangs from it still can, from where they are now. */
    public static boolean holds(Solids blocks, Ledge ledge, double x, double z) {
        double around = Body.HALF * 4;
        return stands(blocks.in(x - around, ledge.top() - LedgeMotion.HANG_BELOW - 0.1, z - around, x + around,
                ledge.top() + Body.HEIGHT + 0.1, z + around), ledge, ledge.alongX() ? x : z);
    }

    private static boolean better(Ledge ledge, double towards, Ledge best, double most, Ledge left) {
        if (best == null) return true;
        if (ledge.same(left) != best.same(left)) return best.same(left);
        return towards > most || towards == most && ledge.top() > best.top();
    }

    private static Ledge edge(List<Solid> solids, Solid solid, int dx, int dz, double x, double z, double reach) {
        double face = dx > 0 ? solid.x0() : dx < 0 ? solid.x1() : dz > 0 ? solid.z0() : solid.z1();
        double away = (dx != 0 ? face - x : face - z) * (dx + dz);
        // A body a hair inside the wall is still before it.
        if (away < Body.HALF - 0.05 || away > reach) return null;
        Ledge ledge = new Ledge(Wall.at(-dx, -dz, face), face, solid.y1());
        return stands(solids, ledge, dx != 0 ? z : x) ? ledge : null;
    }

    /** @param along where the middle of the body is along the wall */
    private static boolean stands(List<Solid> solids, Ledge ledge, double along) {
        boolean alongX = ledge.alongX();
        int in = -ledge.wall().nx() - ledge.wall().nz();
        for (double depth : DEPTHS) {
            double inside = ledge.face() + in * depth;
            if (!covered(solids, alongX ? along : inside, ledge.top(), alongX ? inside : along)) return false;
        }
        double top = ledge.onTop();
        double hang = ledge.before(LedgeMotion.GAP);
        return Body.fits(solids, alongX ? along : top, ledge.top(), alongX ? top : along)
                && Body.fits(solids, alongX ? along : hang, ledge.top() - LedgeMotion.HANG_BELOW, ledge.top() + Body.HEIGHT,
                        alongX ? hang : along);
    }

    private static boolean covered(List<Solid> solids, double x, double top, double z) {
        for (Solid solid : solids) {
            if (solid.firm() && Math.abs(solid.y1() - top) < 1e-3 && solid.x0() <= x && x <= solid.x1() && solid.z0() <= z
                    && z <= solid.z1()) {
                return true;
            }
        }
        return false;
    }
}
