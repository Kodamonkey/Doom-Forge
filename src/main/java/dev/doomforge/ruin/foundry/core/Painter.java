package dev.doomforge.ruin.foundry.core;

/**
 * Draws in the directions of one room: {@code a} goes from west to east, {@code c} from the entrance, in the north,
 * to the far end, and {@code b} up from the floor. 0, 0 is the middle of the first cell and {@code b} 0 is where the feet are.
 */
final class Painter {
    private final Canvas out;
    private final Room room;
    private final int baseX;
    private final int baseY;
    private final int baseZ;
    private final int turns;
    final long seed;

    Painter(Room room, Canvas out) {
        this(room, out, 0);
    }

    private Painter(Room room, Canvas out, int lift) {
        this.out = out;
        this.room = room;
        baseX = room.cx() * Room.PITCH;
        baseY = (room.lower() ? -Room.DROP : 0) + lift;
        baseZ = room.cz() * Room.PITCH;
        turns = room.turns();
        seed = room.seed();
    }

    Room room() {
        return room;
    }

    /** The same place with its zero so many blocks higher. */
    Painter lifted(int blocks) {
        return new Painter(room, out, baseY + (room.lower() ? Room.DROP : 0) + blocks);
    }

    boolean opens(Side side) {
        return side == Side.NORTH || room.opens(side);
    }

    void set(int a, int b, int c, Cell cell) {
        int x = switch (turns) {
            case 1 -> -c;
            case 2 -> -a;
            case 3 -> c;
            default -> a;
        };
        int z = switch (turns) {
            case 1 -> a;
            case 2 -> -c;
            case 3 -> -a;
            default -> c;
        };
        out.set(baseX + x, baseY + b, baseZ + z, cell.turned(turns));
    }

    void set(int a, int b, int c, Mat mat) {
        set(a, b, c, Cell.of(mat));
    }

    void fill(int a0, int b0, int c0, int a1, int b1, int c1, Mat mat) {
        fill(a0, b0, c0, a1, b1, c1, Cell.of(mat));
    }

    void fill(int a0, int b0, int c0, int a1, int b1, int c1, Cell cell) {
        for (int b = Math.min(b0, b1); b <= Math.max(b0, b1); b++) {
            for (int c = Math.min(c0, c1); c <= Math.max(c0, c1); c++) {
                for (int a = Math.min(a0, a1); a <= Math.max(a0, a1); a++) {
                    set(a, b, c, cell);
                }
            }
        }
    }

    /** The same with a worn block here and there. */
    void worn(int a0, int b0, int c0, int a1, int b1, int c1, Mat mat, Mat old, double share) {
        for (int b = Math.min(b0, b1); b <= Math.max(b0, b1); b++) {
            for (int c = Math.min(c0, c1); c <= Math.max(c0, c1); c++) {
                for (int a = Math.min(a0, a1); a <= Math.max(a0, a1); a++) {
                    set(a, b, c, grain(a, b, c) < share ? old : mat);
                }
            }
        }
    }

    /** From 0 to 1, always the same for the same block of the same room. */
    double grain(int a, int b, int c) {
        return Grain.at(seed, a, b, c);
    }

    int pick(int salt, int n) {
        return Grain.pick(seed, salt, n);
    }

    /**
     * On the wall of one side: {@code along} goes from left to right for whoever looks at it from the middle of the
     * room, {@code out} is how far from the middle.
     */
    void onSide(Side side, int along, int b, int away, Cell cell) {
        // Looking north the right hand is east.
        Side right = side.turn(1);
        set(side.dx * away + right.dx * along, b, side.dz * away + right.dz * along, cell);
    }

    void onSide(Side side, int along, int b, int away, Mat mat) {
        onSide(side, along, b, away, Cell.of(mat));
    }
}
