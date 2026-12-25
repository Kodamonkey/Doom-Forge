package dev.doomforge.ruin.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** A ruin while it is being drawn: first as it was built, then what time left of it. */
final class Draft {
    /** As a strength: time leaves the column alone. */
    static final double WHOLE = 9;
    private static final int HEADROOM = 3;

    final Canvas canvas;
    final Random random;
    final Grain grain;
    private final RuinKind kind;
    private final List<Mark> marks = new ArrayList<>();
    /** Cells in which nothing may fall: ways through, and room in front of what is used. */
    private final Set<Long> free = new HashSet<>();

    Draft(RuinKind kind, long seed) {
        this.kind = kind;
        canvas = new Canvas(kind.reach(), kind.low(), kind.high());
        random = new Random(seed);
        grain = new Grain(random.nextLong());
    }

    RuinPlan done(Stage stage) {
        canvas.settle();
        return new RuinPlan(kind, canvas, marks, stage);
    }

    void mark(Mark mark) {
        marks.add(mark);
        canvas.put(mark.x(), mark.y(), mark.z(), Mat.AIR);
        canvas.keep(mark.x(), mark.y() - 1, mark.z());
        free.add(key(mark.x(), mark.y(), mark.z()));
    }

    boolean chance(double share) {
        return random.nextDouble() < share;
    }

    int between(int low, int high) {
        return low + random.nextInt(high - low + 1);
    }

    <T> T one(List<T> of) {
        return of.get(random.nextInt(of.size()));
    }

    // Building.

    /** One paved cell with open air over it. */
    void pave(int x, int z, Mat mat) {
        canvas.put(x, -1, z, mat);
        for (int y = 0; y <= canvas.high(); y++) {
            canvas.fill(x, y, z, Mat.AIR);
        }
    }

    void column(int x, int z, int from, int to, Mat mat) {
        for (int y = from; y <= to; y++) {
            canvas.put(x, y, z, mat);
        }
    }

    void box(int x1, int y1, int z1, int x2, int y2, int z2, Mat mat) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                column(x, z, y1, y2, mat);
            }
        }
    }

    /** Opens a way through whatever is there and keeps it open. */
    void open(int x1, int y1, int z1, int x2, int y2, int z2) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                for (int y = y1; y <= y2; y++) {
                    canvas.put(x, y, z, Mat.AIR);
                    free.add(key(x, y, z));
                }
            }
        }
    }

    /** Nothing falls within this many blocks of here. */
    void leaveFree(int x, int y, int z, int around) {
        for (int i = -around; i <= around; i++) {
            for (int j = -around; j <= around; j++) {
                for (int h = 0; h < HEADROOM; h++) {
                    free.add(key(x + i, y + h, z + j));
                }
            }
        }
    }

    private static long key(int x, int y, int z) {
        return (x + 512L) << 40 | (y + 512L) << 20 | z + 512L;
    }

    void keepColumn(int x, int z, int from, int to) {
        for (int y = from; y <= to; y++) {
            canvas.keep(x, y, z);
        }
    }

    // Time.

    /** How bitten a place is, from 0 to 1, in patches of some blocks. */
    double age(int x, int y, int z) {
        return grain.at(x / 3.5 + 40, y / 3.0 + 40, z / 3.5 + 40);
    }

    /** What is left standing of a column that was {@code full} blocks high: ragged, with whole stretches down. */
    int left(int x, int z, int full, double strength) {
        double wide = grain.at(x / 4.5, 90, z / 4.5);
        double fine = grain.dot(x, 91, z);
        return (int) Math.round(full * Math.min(1, Math.max(0, strength + (wide - 0.5) * 1.5 + (fine - 0.5) * 0.25)));
    }

    /** Breaks off all that is not kept above the height each column is left with. */
    void breakDown(int from, int full, Strength strength) {
        int reach = canvas.reach();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double here = strength.at(x, z);
                if (here >= WHOLE) {
                    continue;
                }
                int left = from + left(x, z, full, here);
                boolean cut = false;
                for (int y = canvas.high(); y > left && y >= from; y--) {
                    if (canvas.solid(x, y, z) && !canvas.kept(x, y, z)) {
                        canvas.put(x, y, z, Mat.AIR);
                        cut = true;
                    }
                }
                if (cut) {
                    chip(x, left, z);
                }
            }
        }
    }

    interface Strength {
        /** From 0, all down, to 1, as it was built, give or take. */
        double at(int x, int z);
    }

    /** The top block of a broken wall is rarely a whole one. */
    private void chip(int x, int y, int z) {
        Mat top = canvas.mat(x, y, z);
        if (y < 0 || canvas.kept(x, y, z) || top != Mat.BRICK && top != Mat.POLISHED && top != Mat.TILE) {
            return;
        }
        double luck = random.nextDouble();
        if (luck < 0.22) {
            canvas.put(x, y, z, Mat.ROUGH_SLAB);
        } else if (luck < 0.45) {
            canvas.put(x, y, z, Mat.ROUGH_STAIR, random.nextInt(4), false);
        } else if (luck < 0.60) {
            canvas.put(x, y, z, Mat.ROUGH);
        }
    }

    /** Bricks crack and crumble in patches, and here and there one has fallen out. */
    void wear(double strength, double holes) {
        int reach = canvas.reach();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                for (int y = canvas.low(); y <= canvas.high(); y++) {
                    int cell = canvas.get(x, y, z);
                    if (cell == Cell.NOTHING) {
                        continue;
                    }
                    double age = age(x, y, z) * 0.75 + grain.dot(x, y, z) * 0.35;
                    Mat mat = Cell.mat(cell);
                    if (y > 0 && !canvas.kept(x, y, z) && mat == Mat.BRICK && age > 1.04 - holes) {
                        canvas.put(x, y, z, Mat.AIR);
                        continue;
                    }
                    Mat now = worn(mat, age + strength);
                    if (now != mat) {
                        canvas.put(x, y, z, Cell.of(now, Cell.side(cell), Cell.flag(cell)));
                    }
                }
            }
        }
    }

    private static Mat worn(Mat mat, double age) {
        return switch (mat) {
            case BRICK -> age > 0.88 ? Mat.ROUGH : age > 0.64 ? Mat.CRACKED : mat;
            case TILE -> age > 0.66 ? Mat.TILE_CRACKED : mat;
            case STAIR -> age > 0.80 ? Mat.ROUGH_STAIR : mat;
            case SLAB -> age > 0.80 ? Mat.ROUGH_SLAB : mat;
            default -> mat;
        };
    }

    /** What came down, on the floor near what is still standing. */
    void rubble(int y, double share) {
        int reach = canvas.reach();
        List<int[]> heaps = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (canvas.solid(x, y - 1, z) && canvas.get(x, y, z) != Cell.NOTHING && !canvas.solid(x, y, z)
                        && full(x, y - 1, z) && !free.contains(key(x, y, z)) && nearWall(x, y, z)
                        && grain.at(x / 2.5, 7, z / 2.5) * 0.7 + random.nextDouble() * 0.5 > 1 - share) {
                    heaps.add(new int[] {x, z});
                }
            }
        }
        for (int[] at : heaps) {
            canvas.put(at[0], y, at[1], debris());
        }
    }

    private boolean full(int x, int y, int z) {
        return canvas.mat(x, y, z).shape() == Mat.Shape.FULL;
    }

    private boolean nearWall(int x, int y, int z) {
        for (int i = 0; i < 4; i++) {
            for (int far = 1; far <= 2; far++) {
                if (full(x + Cell.stepX(i) * far, y, z + Cell.stepZ(i) * far)) {
                    return true;
                }
            }
        }
        return false;
    }

    int debris() {
        double luck = random.nextDouble();
        int side = random.nextInt(4);
        return luck < 0.42 ? Cell.of(Mat.ROUGH_SLAB) : luck < 0.62 ? Cell.of(Mat.ROUGH_STAIR, side, false)
                : luck < 0.76 ? Cell.of(Mat.SLAB) : luck < 0.88 ? Cell.of(Mat.ROUGH) : Cell.of(Mat.STAIR, side, false);
    }

    /** Stones and burnt ground around the ruin, on whatever terrain there is. */
    void outskirts(double from, double to, double share) {
        int reach = canvas.reach();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double r = Math.hypot(x, z);
                if (canvas.floored(x, z) || r < from || r > to) {
                    continue;
                }
                double near = 1 - (r - from) / (to - from);
                double patch = grain.at(x / 4.0, 20, z / 4.0);
                if (patch * near > 0.42) {
                    canvas.groundTo(x, z, patch > 0.7 ? Mat.ROUGH : Mat.GRAVEL);
                }
                if (random.nextDouble() < share * near && !free.contains(key(x, 0, z))) {
                    canvas.drop(x, z, random.nextDouble() < 0.6 ? Cell.of(Mat.ROUGH_SLAB) : debris());
                }
            }
        }
    }
}
