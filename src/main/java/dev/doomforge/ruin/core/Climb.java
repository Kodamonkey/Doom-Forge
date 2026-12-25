package dev.doomforge.ruin.core;

import java.util.ArrayDeque;

/**
 * Where a player with nothing from the tree can get to on a finished drawing: walking, stepping up half a block,
 * jumping one block up, crossing short gaps and letting go of short drops. It asks for less than Minecraft allows,
 * so whatever it reaches is comfortable to reach. Heights are counted in half blocks.
 */
public final class Climb {
    /** Half blocks a body takes up, and those it needs to jump. */
    private static final int BODY = 4;
    private static final int JUMP_ROOM = 6;
    private static final int JUMP_UP = 2;
    /** A fall that does not hurt. */
    private static final int DROP = 6;
    /**
     * From middle to middle of two cells. A running jump lands 4 blocks away on the same height and a little over
     * 3 one block up, measured from the edges.
     */
    private static final double FARTHEST = 3.65;
    private static final int GAP = 3;
    /** Half the width of a body, for the cells a jump brushes. */
    private static final double SIDE = 0.3;

    private final Canvas canvas;
    private final int side;
    private final int low;
    private final boolean[] reached;

    /** From standing on this cell. */
    public Climb(Canvas canvas, Spot from) {
        this.canvas = canvas;
        side = 2 * canvas.reach() + 1;
        low = canvas.low() * 2;
        reached = new boolean[side * side * (canvas.high() * 2 + 2 - low)];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        visit(open, from.x(), from.y() * 2, from.z());
        while (!open.isEmpty()) {
            int[] at = open.poll();
            around(open, at[0], at[1], at[2]);
        }
    }

    /** Whether one can stand in this cell, on its floor or half a block over it. */
    public boolean reaches(int x, int y, int z) {
        return index(x, y * 2, z) >= 0 && (seen(x, y * 2, z) || seen(x, y * 2 + 1, z));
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
        for (int i = -GAP; i <= GAP; i++) {
            for (int j = -GAP; j <= GAP; j++) {
                double far = Math.hypot(i, j);
                if (far == 0 || far > FARTHEST) {
                    continue;
                }
                for (int to = h + JUMP_UP; to >= h - DROP; to--) {
                    if (!seen(x + i, to, z + j) && stands(x + i, to, z + j)
                            && passes(x, h, z, i, to, j)) {
                        visit(open, x + i, to, z + j);
                    }
                }
            }
        }
    }

    private void visit(ArrayDeque<int[]> open, int x, int h, int z) {
        int index = index(x, h, z);
        if (index >= 0 && !reached[index]) {
            reached[index] = true;
            open.add(new int[] {x, h, z});
        }
    }

    /** Every cell between the two is free, from the lower of both to the head of somebody jumping. */
    private boolean passes(int x, int h, int z, int dx, int to, int dz) {
        boolean step = Math.abs(dx) + Math.abs(dz) == 1 && to <= h + 1;
        int head = step ? Math.max(h, to) + BODY : h + JUMP_ROOM;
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
        return free(x, h, z, h + BODY) && holds(x, h - 1, z);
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

    private boolean seen(int x, int h, int z) {
        int index = index(x, h, z);
        return index < 0 || reached[index];
    }

    /** -1 outside of the drawing, where nobody needs to go. */
    private int index(int x, int h, int z) {
        int reach = canvas.reach();
        int index = ((h - low) * side + z + reach) * side + x + reach;
        return Math.abs(x) > reach || Math.abs(z) > reach || h < low || index >= reached.length ? -1 : index;
    }
}
