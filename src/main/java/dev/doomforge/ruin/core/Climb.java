package dev.doomforge.ruin.core;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;

/**
 * Where a player with nothing from the tree can get to on a finished drawing: walking, stepping up half a block,
 * jumping one block up, crossing short gaps and letting go of short drops. It asks for less than Minecraft allows,
 * so whatever it reaches is comfortable to reach. Heights are counted in half blocks. {@link RouteCheck} adds the moves
 * that are learned.
 */
public final class Climb {
    /** Half blocks a body takes up. */
    private static final int BODY = 4;
    /** A fall that does not hurt. */
    private static final int DROP = 6;
    /** Half blocks under an edge that a body hangs. */
    private static final int HANGS = 3;
    /** Half the width of a body, for the cells a jump brushes. */
    private static final double SIDE = 0.3;

    private final Canvas canvas;
    private final int side;
    private final int low;
    private final List<Leap> leaps;
    private final RouteCheck.Where smooth;
    private final RouteCheck.Where shut;
    /** Ways with the hands are believed even where something is a little in the way. */
    private final boolean generous;
    /** Stamina left on arriving, the best way. Negative: nobody arrives. */
    private final float[] left;
    /** 0 not known yet, 1 one can stand there, 2 one cannot. */
    private final byte[] standing;

    /** From standing on this cell. */
    public Climb(Canvas canvas, Spot from) {
        this(canvas, from, List.of(Leap.PLAIN), Float.POSITIVE_INFINITY, (x, y, z) -> false, (x, y, z) -> false, false);
    }

    Climb(Canvas canvas, Spot from, List<Leap> leaps, float stamina, RouteCheck.Where smooth, RouteCheck.Where shut,
            boolean generous) {
        this.canvas = canvas;
        this.leaps = leaps;
        this.smooth = smooth;
        this.shut = shut;
        this.generous = generous;
        side = 2 * canvas.reach() + 1;
        low = canvas.low() * 2;
        left = new float[side * side * (canvas.high() * 2 + 2 - low)];
        standing = new byte[left.length];
        Arrays.fill(left, -1);
        ArrayDeque<int[]> open = new ArrayDeque<>();
        visit(open, from.x(), from.y() * 2, from.z(), stamina);
        while (!open.isEmpty()) {
            int[] at = open.poll();
            around(open, at[0], at[1], at[2]);
        }
    }

    /** Whether one can stand in this cell, on its floor or half a block over it. */
    public boolean reaches(int x, int y, int z) {
        return index(x, y * 2, z) >= 0 && (seen(x, y * 2, z, 0) || seen(x, y * 2 + 1, z, 0));
    }

    /** The same for one height of the feet, in half blocks. */
    public boolean arrives(int x, int half, int z) {
        return index(x, half, z) >= 0 && seen(x, half, z, 0);
    }

    /** Whether one can stand within a step of this cell: enough to use what is in it. */
    public boolean reachesBeside(int x, int y, int z) {
        for (int i = 0; i < 4; i++) {
            for (int h = -1; h <= 1; h++) {
                if (reaches(x + Cell.stepX(i), y + h, z + Cell.stepZ(i))) {
                    return true;
                }
            }
        }
        return false;
    }

    private void around(ArrayDeque<int[]> open, int x, int h, int z) {
        float has = left[index(x, h, z)];
        for (Leap leap : leaps) {
            if (leap.cost() > has || leap.wall() && !wallBeside(x, h, z)) {
                continue;
            }
            float after = has - leap.cost();
            int gap = (int) leap.farthest();
            int lowest = leap.hands() == Leap.Hands.NONE ? h - DROP : h + 1;
            for (int i = -gap; i <= gap; i++) {
                for (int j = -gap; j <= gap; j++) {
                    double far = Math.hypot(i, j);
                    if (far == 0 || far > leap.farthest()) {
                        continue;
                    }
                    for (int to = h + leap.up(); to >= lowest; to--) {
                        if (!seen(x + i, to, z + j, after) && stands(x + i, to, z + j)
                                && (leap.hands() == Leap.Hands.EDGE ? climbs(x, h, z, i, to, j)
                                        : passes(x, h, z, i, to, j, leap.hands() == Leap.Hands.LOW ? to + BODY : h + leap.up() + BODY))) {
                            visit(open, x + i, to, z + j, after);
                        }
                    }
                }
            }
        }
    }

    private boolean wallBeside(int x, int h, int z) {
        for (int away = 1; away <= 2; away++) {
            for (int i = 0; i < 4; i++) {
                int wx = x + away * Cell.stepX(i);
                int wz = z + away * Cell.stepZ(i);
                if (taken(wx, h + 3, wz) || taken(wx, h + 5, wz)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** With the hands on the edge of that floor: the body hangs in the cell before it, and goes up from there. */
    private boolean climbs(int x, int h, int z, int dx, int to, int dz) {
        int ex = x + dx;
        int ez = z + dz;
        for (int i = 0; i < 4; i++) {
            int bx = ex + Cell.stepX(i);
            int bz = ez + Cell.stepZ(i);
            if ((bx - x) * (bx - x) + (bz - z) * (bz - z) > dx * dx + dz * dz || smooth.at((ex + bx) / 2.0 + 0.5, to / 2.0, (ez + bz) / 2.0 + 0.5)
                    || !free(bx, Math.max(h, to - HANGS), bz, to + BODY - 1)) {
                continue;
            }
            if (generous || bx == x && bz == z ? free(x, h, z, generous ? h + BODY : to + BODY)
                    : passes(x, h, z, bx - x, Math.max(h, to - HANGS), bz - z, to + BODY)) {
                return true;
            }
        }
        return false;
    }

    private void visit(ArrayDeque<int[]> open, int x, int h, int z, float stamina) {
        int index = index(x, h, z);
        if (index >= 0 && left[index] < stamina && !shut.at(x + 0.5, h / 2.0, z + 0.5)) {
            left[index] = stamina;
            open.add(new int[] {x, h, z});
        }
    }

    /** Every cell between the two is free, from the lower of both to the head of somebody jumping. */
    private boolean passes(int x, int h, int z, int dx, int to, int dz, int jumping) {
        boolean step = Math.abs(dx) + Math.abs(dz) == 1 && to <= h + 1;
        int head = step ? Math.max(h, to) + BODY : jumping;
        if (!free(x, h, z, head)) {
            return false;
        }
        double length = Math.hypot(dx, dz);
        for (double far = 0; far <= length; far += 0.25) {
            double px = x + 0.5 + dx * far / length;
            double pz = z + 0.5 + dz * far / length;
            for (int side = -1; side <= 1; side += 2) {
                int bx = (int) Math.floor(px - dz / length * SIDE * side);
                int bz = (int) Math.floor(pz + dx / length * SIDE * side);
                if (!(bx == x && bz == z) && !free(bx, Math.max(h, to), bz, head)) {
                    return false;
                }
            }
        }
        return free(x + dx, to, z + dz, Math.max(head, to + BODY));
    }

    private boolean free(int x, int from, int z, int to) {
        for (int h = from; h < to; h++) {
            if (taken(x, h, z)) {
                return false;
            }
        }
        return true;
    }

    private boolean stands(int x, int h, int z) {
        int index = index(x, h, z);
        if (standing[index] == 0) {
            standing[index] = (byte) (free(x, h, z, h + BODY) && holds(x, h - 1, z) ? 1 : 2);
        }
        return standing[index] == 1;
    }

    /** Whether this half of a cell is in the way. */
    private boolean taken(int x, int half, int z) {
        int y = Math.floorDiv(half, 2);
        int cell = canvas.get(x, y, z);
        if (cell == Cell.NOTHING) {
            return y < 0;
        }
        return switch (Cell.mat(cell).shape()) {
            case OPEN -> false;
            case HALF -> Cell.flag(cell) == (Math.floorMod(half, 2) == 1);
            case FULL, STEP, BLOCKED -> true;
        };
    }

    private boolean holds(int x, int half, int z) {
        return taken(x, half, z) && canvas.mat(x, Math.floorDiv(half, 2), z).shape() != Mat.Shape.BLOCKED;
    }

    /** Already there with that much left, or nowhere to be. */
    private boolean seen(int x, int h, int z, float stamina) {
        int index = index(x, h, z);
        return index < 0 || left[index] >= stamina;
    }

    /** -1 outside of the drawing, where nobody needs to go. */
    private int index(int x, int h, int z) {
        int reach = canvas.reach();
        int index = ((h - low) * side + z + reach) * side + x + reach;
        return Math.abs(x) > reach || Math.abs(z) > reach || h < low || index >= left.length ? -1 : index;
    }
}
