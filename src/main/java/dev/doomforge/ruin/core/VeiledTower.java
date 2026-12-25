package dev.doomforge.ruin.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A hollow tower 34 blocks high that ends in a wide crown, hung with grey veils. Outside, a spiral stair goes around
 * it once, broken in three places; inside, ledges climb from one landing to the next. Each landing has a door to the
 * stair, and only the last stretch of the stair reaches the top, where Ysra waits among five pillars. No jump asks
 * for more than a plain one ({@link Climb} proves it on the finished drawing).
 */
final class VeiledTower {
    private static final String LOOT = "doomforge:chests/veiled_tower";
    static final int TOP = 34;
    private static final double SHAFT = 8.4;
    private static final double HOLLOW = 6.4;
    private static final double STAIR = 10.6;
    private static final double CROWN = 12.6;
    private static final int CROWN_FROM = 28;
    /** Turns the stair makes on its way up. */
    private static final double TURNS = 1.12;
    private static final int PILLARS = 5;
    private static final double PILLARS_AT = 7.6;
    private static final double LEDGE_IN = 3.5;
    /** Half the width of a ledge and of a landing, in radians. */
    private static final double LEDGE = Math.toRadians(16);
    private static final double LANDING = Math.toRadians(38);

    private final Draft d;
    private final Canvas c;
    /** 1 goes up clockwise, -1 the other way. */
    private final int spin;
    private final double start;
    private final int[] landings;
    /** Heights between which the stair is gone, two by two. */
    private final int[] gaps;

    private VeiledTower(long seed) {
        d = new Draft(RuinKind.VEILED_TOWER, seed);
        c = d.canvas;
        spin = d.chance(0.5) ? 1 : -1;
        start = Math.PI / 2 + spin * Math.toRadians(24); // Next to the door, which looks south.
        int first = d.between(8, 9);
        int second = first + d.between(8, 9);
        landings = new int[] {first, second, d.between(25, 26)};
        gaps = new int[] {first - 5, first - 2, second - 5, second - 2, landings[2] - 5, landings[2] - 2};
    }

    static RuinPlan draw(long seed) {
        return new VeiledTower(seed).draw();
    }

    private RuinPlan draw() {
        shaft();
        crown();
        stair();
        d.wear(0, 0.10);
        breaches();
        for (int i = 0; i < landings.length; i++) {
            landing(i);
        }
        ledges();
        door();
        List<Spot> pillars = top();
        veils();
        ash();
        guards();
        d.rubble(0, 0.3);
        return d.done(new Stage(new Spot(0, TOP, 0), 12, new Spot(0, 0, 12), pillars));
    }

    private double angle(int x, int z) {
        return Math.atan2(z, x);
    }

    /** Angle of the stair at this height. */
    private double stairAt(double y) {
        return start + spin * y / TOP * TURNS * 2 * Math.PI;
    }

    /** From 0 to a whole turn, how far this angle is from another in the sense of the climb. */
    private double ahead(double angle, double from) {
        double turn = spin * (angle - from) % (2 * Math.PI);
        return turn < 0 ? turn + 2 * Math.PI : turn;
    }

    /** The shorter way between two angles. */
    private static double apart(double a, double b) {
        return Math.abs(Math.IEEEremainder(a - b, 2 * Math.PI));
    }

    private void shaft() {
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                double r = Math.hypot(x, z);
                if (r > STAIR) {
                    continue;
                }
                d.pave(x, z, r <= HOLLOW ? Mat.TILE : Mat.POLISHED);
                double turn = (Math.toDegrees(angle(x, z)) + 360) % 45;
                boolean rib = turn < 9;
                for (int y = 0; y < TOP; y++) {
                    boolean foot = r <= SHAFT + 1.3 * (1 - y / 5.0) && y < 5 && r > HOLLOW;
                    if (r > HOLLOW && r <= SHAFT || foot) {
                        boolean band = y == 0 || y == 12 || y == 13 || y == 24;
                        c.put(x, y, z, band || rib ? Mat.POLISHED : Mat.BRICK);
                    }
                }
            }
        }
        for (int i = 0; i < 8; i++) { // Letters of sorcery around two of the bands.
            double a = Math.toRadians(22.5 + 45 * i);
            int x = (int) Math.round(8 * Math.cos(a));
            int z = (int) Math.round(8 * Math.sin(a));
            c.put(x, 13, z, Mat.GREEN_RUNE);
            c.put(x, 24, z, Mat.GREEN_RUNE);
        }
        for (int i = 0; i < 14; i++) { // Slits.
            double a = d.random.nextDouble() * 2 * Math.PI;
            int y = d.between(4, 26);
            for (double r = HOLLOW - 0.5; r <= SHAFT + 0.5; r += 0.5) {
                d.column((int) Math.round(r * Math.cos(a)), (int) Math.round(r * Math.sin(a)), y, y + 1, Mat.AIR);
            }
        }
    }

    private void crown() {
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double r = Math.hypot(x, z);
                if (r > CROWN) {
                    continue;
                }
                double turn = (Math.toDegrees(angle(x, z)) + 360) % 24;
                for (int y = CROWN_FROM; y < TOP; y++) {
                    double out = SHAFT + (CROWN - SHAFT) * Math.min(1, (y - CROWN_FROM + 1) / 5.0);
                    boolean corbel = y >= TOP - 2 || turn < 13;
                    if (r > HOLLOW && r <= out && corbel) {
                        c.put(x, y, z, y == TOP - 2 ? Mat.IRON : y == TOP - 1 ? Mat.POLISHED : Mat.BRICK);
                    }
                }
                c.put(x, TOP - 1, z, r > CROWN - 1.2 || Math.abs(r - 5) < 0.6 ? Mat.POLISHED : Mat.TILE);
                for (int y = TOP; y <= c.high(); y++) {
                    c.put(x, y, z, Mat.AIR);
                }
            }
        }
    }

    private void stair() {
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                double r = Math.hypot(x, z);
                if (r <= SHAFT || r > STAIR) {
                    continue;
                }
                double turn = ahead(angle(x, z), start) / (2 * Math.PI);
                for (int lap = 0; lap < 2; lap++) {
                    int half = (int) Math.floor((turn + lap) / TURNS * TOP * 2) + 1;
                    if (half > TOP * 2) {
                        break;
                    }
                    int y = (half - 1) / 2;
                    if (gone(half / 2.0, x, z)) {
                        continue;
                    }
                    for (int h = 0; h < 4; h++) {
                        c.put(x, y + 1 + h, z, Mat.AIR);
                    }
                    if (half % 2 == 1) {
                        c.put(x, y, z, Mat.SLAB);
                        c.put(x, y - 1, z, y == 0 || r < 9.5 ? Mat.BRICK : Mat.SLAB, 0, true);
                    } else {
                        c.put(x, y, z, Mat.POLISHED);
                    }
                    c.keep(x, y, z);
                    c.keep(x, y - 1, z);
                }
            }
        }
    }

    private boolean gone(double y, int x, int z) {
        double ragged = d.grain.dot(x, 3, z) - 0.5;
        for (int i = 0; i < gaps.length; i += 2) {
            if (y > gaps[i] + ragged && y < gaps[i + 1] + ragged) {
                return true;
            }
        }
        return false;
    }

    private void landing(int i) {
        int y = landings[i];
        double at = stairAt(y);
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                double r = Math.hypot(x, z);
                double off = apart(angle(x, z), at);
                if (r <= HOLLOW && r >= 2 && off <= LANDING) {
                    slabOf(x, y, z, r);
                } else if (r > HOLLOW && r <= STAIR && off * r <= 1.7) { // The door, with its sill out to the stair.
                    if (r <= SHAFT + 0.3) {
                        c.put(x, y - 1, z, Mat.POLISHED);
                        c.keep(x, y - 1, z);
                        for (int h = 0; h < 3; h++) {
                            c.put(x, y + h, z, Mat.AIR);
                        }
                        c.put(x, y + 3, z, Mat.IRON);
                    } else if (!c.solid(x, y - 1, z) && !c.solid(x, y, z)) {
                        c.put(x, y - 1, z, Mat.SLAB, 0, true);
                        c.keep(x, y - 1, z);
                    }
                }
            }
        }
    }

    /** A cell to stand on at this height, with room over it and a corbel under it near the wall. */
    private void slabOf(int x, int y, int z, double r) {
        c.put(x, y - 1, z, r < 4.5 ? Mat.POLISHED : Mat.TILE);
        c.keep(x, y - 1, z);
        if (r > 5.3) {
            c.fill(x, y - 2, z, Mat.BRICK);
        }
        for (int h = 0; h < 4; h++) {
            c.put(x, y + h, z, Mat.AIR);
        }
    }

    /** From the floor to the first landing and from each landing to the next: one block up for each short jump. */
    private void ledges() {
        int from = 0;
        double at = start - spin * Math.toRadians(20);
        for (int y : landings) {
            double end = stairAt(y);
            double way = ahead(end, at);
            int count = y - from;
            double wanted = count * Math.toRadians(50);
            while (way + Math.PI < wanted) {
                way += 2 * Math.PI;
            }
            for (int i = 1; i < count; i++) {
                ledge(from + i, at + spin * way * i / count);
                letter(from + i + 1, at + spin * way * i / count);
            }
            letter(y + 2, end + Math.toRadians(27));
            letter(y + 2, end - Math.toRadians(27));
            from = y;
            at = end;
        }
    }

    private void ledge(int y, double at) {
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                double r = Math.hypot(x, z);
                if (r > SHAFT || r < LEDGE_IN || apart(angle(x, z), at) * r > Math.max(1.3, LEDGE * r)) {
                    continue;
                }
                if (r <= HOLLOW) {
                    slabOf(x, y, z, r);
                } else { // What holds it, where the wall is gone.
                    c.fill(x, y - 1, z, Mat.ROUGH);
                    c.fill(x, y - 2, z, Mat.ROUGH);
                }
            }
        }
    }

    /** Three great holes in the wall across from the way up, in the sun as in the moon. */
    private void breaches() {
        int from = 0;
        double at = start - spin * Math.toRadians(20);
        for (int top : landings) {
            double end = stairAt(top);
            double half = at + spin * ahead(end, at) / 2;
            double best = half;
            int middle = (from + top) / 2 + 2;
            // Where neither the ledges nor the stair pass at that height.
            for (int i = 0; i < 24; i++) {
                double a = half + i * Math.PI / 12;
                if (clear(a, middle) > clear(best, middle)) {
                    best = a;
                }
            }
            breach(best, middle);
            from = top;
            at = end;
        }
    }

    private double clear(double angle, int y) {
        double nearest = apart(angle, stairAt(y));
        for (int dy = -3; dy <= 3; dy++) {
            nearest = Math.min(nearest, apart(angle, stairAt(y + dy)));
        }
        return nearest;
    }

    private void breach(double at, int middle) {
        for (int x = -11; x <= 11; x++) {
            for (int z = -11; z <= 11; z++) {
                double r = Math.hypot(x, z);
                if (r <= HOLLOW || r > SHAFT + 0.3) {
                    continue;
                }
                double off = apart(angle(x, z), at) * r / 2.8;
                for (int y = Math.max(2, middle - 4); y <= middle + 4; y++) {
                    double rough = 0.5 * (d.grain.dot(x, y, z) - 0.5);
                    double up = (y - middle) / 3.8;
                    if (off * off + up * up + rough < 1) {
                        c.put(x, y, z, Mat.AIR);
                    }
                }
            }
        }
    }

    /** One that still glows, in the wall at the height of the eyes: the way up is dark, but it is seen. */
    private void letter(int y, double at) {
        for (double r = HOLLOW - 0.4; r < SHAFT; r += 0.25) {
            int x = (int) Math.round(r * Math.cos(at));
            int z = (int) Math.round(r * Math.sin(at));
            if (c.solid(x, y, z)) {
                c.put(x, y, z, Mat.GREEN_RUNE);
                return;
            }
        }
    }

    private void door() {
        for (int z = 5; z <= 12; z++) {
            for (int x = -1; x <= 1; x++) {
                d.open(x, 0, z, x, 3, z);
                d.pave(x, z, Mat.POLISHED);
            }
        }
        for (int z = 7; z <= 9; z++) {
            c.put(-1, 3, z, Mat.STAIR, 3, true);
            c.put(1, 3, z, Mat.STAIR, 1, true);
            for (int x = -1; x <= 1; x++) {
                c.put(x, 4, z, Mat.IRON);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            c.put(side * 2, 2, 9, Mat.GREEN_RUNE);
            c.keep(side * 2, 2, 9);
        }
        d.leaveFree(0, 0, 4, 2);
        int side = -spin; // Away from the first step.
        int x = side * 3;
        for (int i = -1; i <= 1; i++) {
            d.pave(x + i, 12, Mat.POLISHED);
            d.pave(x + i, 13, Mat.TILE_CRACKED);
        }
        d.mark(Mark.of(Mark.Kind.STELE, x, 0, 12, 2, "tower_1"));
        d.leaveFree(x, 0, 13, 1);
    }

    private List<Spot> top() {
        double end = stairAt(TOP);
        // The low rim: it stops a push, not a jump. It opens where the stair arrives.
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double r = Math.hypot(x, z);
                if (r > CROWN - 1.1 && r <= CROWN && c.solid(x, TOP - 1, z)) {
                    double turn = (Math.toDegrees(angle(x, z)) + 360) % 24;
                    boolean merlon = turn < 9;
                    c.put(x, TOP, z, merlon ? Mat.POLISHED : Mat.WALL);
                    if (merlon && d.grain.at(x / 3.0, 50, z / 3.0) > 0.4) {
                        c.put(x, TOP + 1, z, Mat.STAIR, Cell.sideOf(x, z), false);
                    }
                }
            }
        }
        List<Spot> pillars = new ArrayList<>();
        double first = end + spin * Math.toRadians(36);
        for (int i = 0; i < PILLARS; i++) {
            double a = first + i * 2 * Math.PI / PILLARS;
            int x = (int) Math.round(PILLARS_AT * Math.cos(a));
            int z = (int) Math.round(PILLARS_AT * Math.sin(a));
            int height = d.between(4, 6);
            d.column(x, z, TOP, TOP + height - 1, Mat.PILLAR);
            c.put(x, TOP, z, Mat.POLISHED);
            c.put(x, TOP + 2, z, Mat.GREEN_RUNE);
            if (height > 4) {
                c.put(x, TOP + height - 1, z, Mat.CHISELED);
                for (int s = 0; s < 4; s++) {
                    if (d.chance(0.6)) {
                        c.put(x + Cell.stepX(s), TOP + height - 1, z + Cell.stepZ(s), Mat.STAIR, s + 2, true);
                    }
                }
            } else {
                c.put(x, TOP + height - 1, z, Mat.ROUGH_STAIR, d.random.nextInt(4), false);
            }
            c.put(x, TOP - 1, z, Mat.CHISELED);
            pillars.add(new Spot(x, TOP, z));
        }
        // Read before the last step: what she says of herself.
        double read = end + spin * Math.toRadians(14);
        int x = (int) Math.round(10.2 * Math.cos(read));
        int z = (int) Math.round(10.2 * Math.sin(read));
        d.mark(Mark.of(Mark.Kind.STELE, x, TOP, z, Cell.sideOf(-x, -z), "tower_2"));
        return pillars;
    }

    /** Long strips of cloth from the edge of the crown, torn at different lengths. */
    private void veils() {
        for (int x = -13; x <= 13; x++) {
            for (int z = -13; z <= 13; z++) {
                double r = Math.hypot(x, z);
                if (r <= CROWN || r > CROWN + 1.1) {
                    continue;
                }
                int in = Cell.sideOf(-x, -z);
                if (!c.solid(x + Cell.stepX(in), TOP - 1, z + Cell.stepZ(in))) {
                    continue;
                }
                double strip = d.grain.at(angle(x, z) * 4 + 30, 80, 0);
                if (strip < 0.42) {
                    continue;
                }
                int length = 4 + (int) Math.round(strip * 12 + 3 * d.grain.dot(x, 81, z));
                for (int i = 0; i < length; i++) {
                    c.put(x, TOP - 1 - i, z, Mat.VEIL, in, i == length - 1);
                }
            }
        }
    }

    /** Ash has drifted against the tower and lies thick inside it: a fall ends there. */
    private void ash() {
        for (int x = -18; x <= 18; x++) {
            for (int z = -18; z <= 18; z++) {
                double r = Math.hypot(x, z);
                if (r <= HOLLOW && r > 0 && !(Math.abs(x) <= 1 && z > 3)) {
                    c.put(x, -1, z, Mat.ASH);
                } else if (c.floored(x, z)) {
                    if (r > SHAFT && c.mat(x, -1, z) == Mat.POLISHED && c.mat(x, 0, z) == Mat.AIR
                            && !(Math.abs(x) <= 4 && z > 0)) {
                        c.put(x, -1, z, Mat.ASH);
                    }
                } else if (r < 15 + 3 * (d.grain.at(x / 3.0, 30, z / 3.0) - 0.3) && !(Math.abs(x) <= 1 && z > 0)) {
                    c.groundTo(x, z, Mat.ASH);
                }
            }
        }
    }

    private void guards() {
        trap(0, 0, 0, 7, "doomforge:cinderling", 3);
        Spot low = on(0, 4.4);
        Spot high = on(1, 4.4);
        trap(low.x(), low.y(), low.z(), 6, "doomforge:lantern_wraith", 1);
        d.mark(Mark.trap(high.x(), high.y(), high.z(), TrapPlan.of(6, new TrapPlan.Group("doomforge:cinderling", 2),
                new TrapPlan.Group("doomforge:lantern_wraith", 1)), false));
        // One chest on the way and one at the last landing, for whoever looks before going up.
        chest(0);
        chest(2);
        d.mark(Mark.trap(0, TOP, 0, TrapPlan.of(10, new TrapPlan.Group("doomforge:ysra", 1)), true));
    }

    private void trap(int x, int y, int z, int wake, String kind, int count) {
        d.mark(Mark.trap(x, y, z, TrapPlan.of(wake, new TrapPlan.Group(kind, count)), false));
    }

    private Spot on(int landing, double r) {
        double a = stairAt(landings[landing]);
        return new Spot((int) Math.round(r * Math.cos(a)), landings[landing], (int) Math.round(r * Math.sin(a)));
    }

    private void chest(int landing) {
        double a = stairAt(landings[landing]) - spin * LANDING * 0.72;
        int x = (int) Math.round(5.4 * Math.cos(a));
        int z = (int) Math.round(5.4 * Math.sin(a));
        int y = landings[landing];
        c.put(x, y - 1, z, Mat.POLISHED);
        d.mark(Mark.of(Mark.Kind.CHEST, x, y, z, Cell.sideOf(-x, -z), LOOT));
    }
}
