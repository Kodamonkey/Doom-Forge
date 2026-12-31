package dev.doomforge.ruin.core;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;

/**
 * Where a ruin is drawn, block by block, around its middle. Height 0 is the first cell above the floor, so the floor
 * is at -1 and what goes into the ground is below.
 */
public final class Canvas {
    private final int reach;
    private final int low;
    private final int high;
    private final int side;
    private final int[] cells;
    private final boolean[] firm;
    /** What takes the place of the topmost block of the ground there, and what falls on it. */
    private final int[] ground;
    private final int[] fallen;

    Canvas(int reach, int low, int high) {
        this.reach = reach;
        this.low = low;
        this.high = high;
        side = 2 * reach + 1;
        cells = new int[side * side * (high - low + 1)];
        firm = new boolean[cells.length];
        ground = new int[side * side];
        fallen = new int[side * side];
        Arrays.fill(cells, Cell.NOTHING);
        Arrays.fill(ground, Cell.NOTHING);
        Arrays.fill(fallen, Cell.NOTHING);
    }

    /** Blocks from the middle to each edge. */
    public int reach() {
        return reach;
    }

    public int low() {
        return low;
    }

    public int high() {
        return high;
    }

    private boolean in(int x, int y, int z) {
        return Math.abs(x) <= reach && Math.abs(z) <= reach && y >= low && y <= high;
    }

    private int index(int x, int y, int z) {
        return ((y - low) * side + z + reach) * side + x + reach;
    }

    /** {@link Cell#NOTHING} outside too. */
    public int get(int x, int y, int z) {
        return in(x, y, z) ? cells[index(x, y, z)] : Cell.NOTHING;
    }

    public Mat mat(int x, int y, int z) {
        int cell = get(x, y, z);
        return cell == Cell.NOTHING ? Mat.AIR : Cell.mat(cell);
    }

    boolean solid(int x, int y, int z) {
        return mat(x, y, z).solid();
    }

    public int ground(int x, int z) {
        return in(x, low, z) ? ground[index(x, low, z)] : Cell.NOTHING;
    }

    public int fallen(int x, int z) {
        return in(x, low, z) ? fallen[index(x, low, z)] : Cell.NOTHING;
    }

    void put(int x, int y, int z, int cell) {
        if (in(x, y, z)) {
            cells[index(x, y, z)] = cell;
        }
    }

    void put(int x, int y, int z, Mat mat) {
        put(x, y, z, Cell.of(mat));
    }

    void put(int x, int y, int z, Mat mat, int facing, boolean flag) {
        put(x, y, z, Cell.of(mat, facing, flag));
    }

    /** Only where nothing solid stands yet. */
    void fill(int x, int y, int z, Mat mat) {
        if (!solid(x, y, z)) {
            put(x, y, z, mat);
        }
    }

    /** Time does not touch it. */
    void keep(int x, int y, int z) {
        if (in(x, y, z)) {
            firm[index(x, y, z)] = true;
        }
    }

    boolean kept(int x, int y, int z) {
        return in(x, y, z) && firm[index(x, y, z)];
    }

    void groundTo(int x, int z, Mat mat) {
        if (in(x, low, z)) {
            ground[index(x, low, z)] = Cell.of(mat);
        }
    }

    void drop(int x, int z, int cell) {
        if (in(x, low, z)) {
            fallen[index(x, low, z)] = cell;
        }
    }

    /** Whether the drawing has a floor in this column, and with it needs the ground to reach up to it. */
    public boolean floored(int x, int z) {
        return solid(x, -1, z);
    }

    /** The same drawing with this standing in these cells as well. */
    public Canvas with(Collection<Spot> more, Mat mat) {
        Canvas out = new Canvas(reach, low, high);
        System.arraycopy(cells, 0, out.cells, 0, cells.length);
        System.arraycopy(firm, 0, out.firm, 0, firm.length);
        System.arraycopy(ground, 0, out.ground, 0, ground.length);
        System.arraycopy(fallen, 0, out.fallen, 0, fallen.length);
        for (Spot spot : more) {
            out.put(spot.x(), spot.y(), spot.z(), mat);
        }
        return out;
    }

    /** The same drawing after turning it clockwise around its middle. */
    Canvas turned(int quarters) {
        if ((quarters & 3) == 0) {
            return this;
        }
        Canvas out = new Canvas(reach, low, high);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                Spot to = new Spot(x, 0, z).turned(quarters);
                for (int y = low; y <= high; y++) {
                    out.cells[out.index(to.x(), y, to.z())] = Cell.turned(cells[index(x, y, z)], quarters);
                    out.firm[out.index(to.x(), y, to.z())] = firm[index(x, y, z)];
                }
                out.ground[out.index(to.x(), low, to.z())] = Cell.turned(ground[index(x, low, z)], quarters);
                out.fallen[out.index(to.x(), low, to.z())] = Cell.turned(fallen[index(x, low, z)], quarters);
            }
        }
        return out;
    }

    /** Takes away whatever hangs in the air: all that no chain of blocks ties to the floor. */
    void settle() {
        boolean[] held = new boolean[cells.length];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                for (int y = low; y <= -1; y++) {
                    if (solid(x, y, z)) {
                        held[index(x, y, z)] = true;
                        open.add(new int[] {x, y, z});
                    }
                }
            }
        }
        while (!open.isEmpty()) {
            int[] at = open.poll();
            for (int i = 0; i < 6; i++) {
                int x = at[0] + (i < 4 ? Cell.stepX(i) : 0);
                int z = at[2] + (i < 4 ? Cell.stepZ(i) : 0);
                int y = at[1] + (i == 4 ? 1 : i == 5 ? -1 : 0);
                if (solid(x, y, z) && !held[index(x, y, z)]) {
                    held[index(x, y, z)] = true;
                    open.add(new int[] {x, y, z});
                }
            }
        }
        for (int i = 0; i < cells.length; i++) {
            if (!held[i] && cells[i] != Cell.NOTHING && Cell.mat(cells[i]).solid()) {
                cells[i] = Cell.of(Mat.AIR);
            }
        }
    }
}
