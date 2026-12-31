package dev.doomforge.camp.core;

import dev.doomforge.ruin.core.Canvas;
import dev.doomforge.ruin.core.Cell;
import dev.doomforge.ruin.core.Mark;
import dev.doomforge.ruin.core.Mat;
import dev.doomforge.ruin.core.Spot;
import java.util.BitSet;
import java.util.List;

/** How a body and an eye meet a drawing with all that stands in it. Heights are those of the feet, in half blocks. */
final class Grounds {
    /** Half blocks that a body takes up. */
    static final int BODY = 4;
    /** Half blocks that a jump gets up. */
    static final int JUMPS = 2;
    /** Half blocks that hands on an edge climb: fewer than the first, and whoever hangs there would have no room for their feet. */
    static final int HANGS = 4;
    static final int CLIMBS = 6;
    /** A fall that neither hurts nor is heard. */
    static final int DROPS = 6;
    /** The same onto straw. */
    static final int DROPS_SOFTLY = 14;
    private static final double GLANCE = 0.2;

    private final Canvas canvas;
    private final int reach;
    private final int side;
    private final int low;
    private final int heights;
    /** Halves of a cell that are in the way of a body. */
    private final BitSet taken;
    /** And of an eye: only what fills all of it. Of the rest nobody is sure to be hidden. */
    private final BitSet dark;
    /** Halves that hold nobody although they are in the way. */
    private final BitSet slippery;
    /** Halves whose top fills the cell, so that hands can hold on to it. A stair's does not. */
    private final BitSet edges;
    private final BitSet soft;

    /** @param own what has been brought there: boxes and straw, which is all that is in anybody's way */
    Grounds(Canvas drawing, List<Mark> marks, List<Own> own) {
        canvas = drawing.with(own.stream().filter(o -> o.thing() == Own.Thing.BOX || o.thing() == Own.Thing.BALE).map(Own::at).toList(), Mat.BARREL);
        reach = canvas.reach();
        side = 2 * reach + 1;
        low = canvas.low() * 2;
        heights = (canvas.high() + 1) * 2 - low;
        taken = new BitSet(side * side * heights);
        dark = new BitSet(side * side * heights);
        slippery = new BitSet(side * side * heights);
        edges = new BitSet(side * side * heights);
        for (int y = canvas.low(); y <= canvas.high(); y++) {
            for (int z = -reach; z <= reach; z++) {
                for (int x = -reach; x <= reach; x++) {
                    int cell = canvas.get(x, y, z);
                    int at = index(x, y * 2, z);
                    int above = at + side * side;
                    if (cell == Cell.NOTHING) { // The ground of the place, as flat as it is drawn.
                        taken.set(at, y < 0);
                        taken.set(above, y < 0);
                        dark.set(at, y < 0);
                        dark.set(above, y < 0);
                        continue;
                    }
                    Mat.Shape shape = Cell.mat(cell).shape();
                    boolean top = Cell.flag(cell);
                    taken.set(at, shape != Mat.Shape.OPEN && !(shape == Mat.Shape.HALF && top));
                    taken.set(above, shape != Mat.Shape.OPEN && !(shape == Mat.Shape.HALF && !top));
                    dark.set(at, shape == Mat.Shape.FULL || shape == Mat.Shape.HALF && !top);
                    dark.set(above, shape == Mat.Shape.FULL || shape == Mat.Shape.HALF && top);
                    edges.set(at, shape == Mat.Shape.HALF && !top);
                    edges.set(above, shape == Mat.Shape.FULL || shape == Mat.Shape.HALF && top);
                    slippery.set(at, shape == Mat.Shape.BLOCKED);
                    slippery.set(above, shape == Mat.Shape.BLOCKED);
                }
            }
        }
        soft = new BitSet(side * side * heights);
        own.stream().filter(o -> o.thing() == Own.Thing.BALE)
                .forEach(o -> soft.set(index(o.at().x(), o.at().y() * 2 + 1, o.at().z())));
        for (Mark mark : marks) { // Statues, chests and steles, which the drawing keeps apart.
            if (mark.kind() != Mark.Kind.TRAP) {
                int tall = mark.kind() == Mark.Kind.CHEST ? 2 : 4;
                for (int h = mark.y() * 2; h < mark.y() * 2 + tall; h++) {
                    taken.set(index(mark.x(), h, mark.z()));
                    slippery.set(index(mark.x(), h, mark.z()));
                }
            }
        }
    }

    Canvas canvas() { return canvas; }

    private int index(int x, int h, int z) {
        return ((h - low) * side + z + reach) * side + x + reach;
    }

    private boolean in(int x, int h, int z) {
        return Math.abs(x) <= reach && Math.abs(z) <= reach && h >= low && h < low + heights;
    }

    boolean stands(int x, int h, int z) {
        return in(x, h - 1, z) && in(x, h + BODY, z) && taken.get(index(x, h - 1, z)) && !slippery.get(index(x, h - 1, z))
                && free(x, h, z, h + BODY);
    }

    /** The lowest place of this column, from this height up, where one can stand. {@link Integer#MIN_VALUE} if there is none. */
    int floor(int x, int from, int to, int z) {
        for (int h = from; h <= to; h++) {
            if (stands(x, h, z)) {
                return h;
            }
        }
        return Integer.MIN_VALUE;
    }

    boolean free(int x, int from, int z, int to) {
        for (int h = from; h < to; h++) {
            if (!in(x, h, z) || taken.get(index(x, h, z))) {
                return false;
            }
        }
        return true;
    }

    /** From one cell to the one beside it, on foot, with the hands or letting go. */
    boolean passes(int x, int h, int z, int tx, int th, int tz) {
        return climbs(th - h, tx, th, tz) && h - th <= (soft.get(index(tx, th - 1, tz)) ? DROPS_SOFTLY : DROPS) && (th >= h ? free(x, h, z, th + BODY) : free(tx, th, tz, h + BODY));
    }

    private boolean climbs(int up, int tx, int th, int tz) {
        return up <= JUMPS || up >= HANGS && up <= CLIMBS && edges.get(index(tx, th - 1, tz));
    }

    boolean sees(double x, double y, double z, double tx, double ty, double tz) {
        double far = Math.sqrt((tx - x) * (tx - x) + (ty - y) * (ty - y) + (tz - z) * (tz - z));
        double share = GLANCE / far;
        for (double at = share; at < 1; at += share) {
            int cx = (int) Math.floor(x + (tx - x) * at);
            int h = (int) Math.floor(2 * (y + (ty - y) * at));
            int cz = (int) Math.floor(z + (tz - z) * at);
            if (in(cx, h, cz) && dark.get(index(cx, h, cz))) {
                return false;
            }
        }
        return true;
    }

    static double away(Spot a, Spot b) { return Math.hypot(a.x() - b.x(), a.z() - b.z()); }
}
