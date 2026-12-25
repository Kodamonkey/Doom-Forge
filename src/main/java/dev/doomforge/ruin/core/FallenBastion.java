package dev.doomforge.ruin.core;

import java.util.ArrayList;
import java.util.List;

/**
 * A round yard behind a thick wall, with a gate, two towers on the wall and a ring of stone knights looking at the
 * middle, where Oren waits.
 */
final class FallenBastion {
    private static final String LOOT = "doomforge:chests/fallen_bastion";
    /** The wall, from its inner face to its outer one, and how high one walks on it. */
    private static final double INNER = 16.5;
    private static final double OUTER = 19.4;
    private static final int WALK = 7;
    private static final int GATE = 2;
    private static final int KNIGHTS = 10;
    private static final double KNIGHTS_AT = 14.9;
    private static final int ARENA = 15;
    /** Radius of a tower and of the room in it. */
    private static final double TOWER = 5.4;
    private static final double ROOM = 3.7;

    private final Draft d;
    private final Canvas c;

    private FallenBastion(long seed) {
        d = new Draft(RuinKind.FALLEN_BASTION, seed);
        c = d.canvas;
    }

    static RuinPlan draw(long seed) {
        return new FallenBastion(seed).draw();
    }

    private RuinPlan draw() {
        yard();
        wall();
        d.breakDown(3, WALK - 1, (x, z) -> Math.hypot(x, z) < INNER - 1 ? Draft.WHOLE : Math.abs(x) <= 5 && z > 0 ? 1.1 : 0.66);
        gate();
        double first = Math.toRadians(d.between(18, 40));
        double second = Math.toRadians(180 - d.between(18, 40));
        boolean tallFirst = d.chance(0.5);
        int height = d.between(14, 17);
        tower(first, tallFirst, height);
        tower(second, !tallFirst, height);
        knights();
        braziers();
        d.wear(0, 0.06);
        d.rubble(0, 0.34);
        Spot entrance = new Spot(0, 0, 23);
        d.mark(Mark.trap(0, 0, 0, TrapPlan.of(12, new TrapPlan.Group("doomforge:oren", 1)), true));
        // One of the knights keeps the gate: it teaches what the one inside will ask for.
        d.mark(Mark.trap(0, 0, 21, TrapPlan.of(9, new TrapPlan.Group("doomforge:rune_knight", 1)), false));
        d.outskirts(18, 26, 0.2);
        return d.done(new Stage(new Spot(0, 0, 0), ARENA, entrance, List.of()));
    }

    private void yard() {
        for (int x = -24; x <= 24; x++) {
            for (int z = -24; z <= 24; z++) {
                double r = Math.hypot(x, z);
                boolean forecourt = Math.abs(x) <= 4 && z > 0 && z <= 24;
                if (r > OUTER && !forecourt) {
                    continue;
                }
                double gone = d.grain.at(x / 3.5, 60, z / 3.5);
                double spoke = Math.abs(Math.sin(Math.atan2(z, x) * 4)) * r;
                Mat mat = Math.abs(r - 5) < 0.6 || Math.abs(r - 13) < 0.6 ? Mat.POLISHED
                        : r < 12.5 && r > 5.5 && spoke < 1.0 ? Mat.POLISHED
                        : r > 6 && gone > 0.78 ? Mat.EARTH : r > 6 && gone > 0.7 ? Mat.ROUGH : Mat.TILE;
                d.pave(x, z, mat);
            }
        }
        // Eight letters around the oath, still warm.
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            c.put((int) Math.round(5 * Math.cos(a)), -1, (int) Math.round(5 * Math.sin(a)), Mat.RUNE);
        }
    }

    private void wall() {
        for (int x = -20; x <= 20; x++) {
            for (int z = -20; z <= 20; z++) {
                double r = Math.hypot(x, z);
                double turn = (Math.toDegrees(Math.atan2(z, x)) + 360) % 360;
                boolean pier = turn % 24 < 6;
                if (r >= INNER && r <= OUTER) {
                    d.column(x, z, 0, WALK - 1, Mat.BRICK);
                    c.put(x, 0, z, Mat.POLISHED);
                    c.put(x, WALK - 1, z, Mat.TILE);
                    if (r > OUTER - 1) {
                        c.put(x, 4, z, pier ? Mat.POLISHED : Mat.BRICK);
                        c.put(x, WALK, z, Mat.BRICK);
                        if (turn % 12 < 7) {
                            c.put(x, WALK + 1, z, pier ? Mat.POLISHED : Mat.BRICK);
                        }
                    }
                } else if (r >= INNER - 1 && r < INNER && pier) {
                    d.column(x, z, 0, WALK - 2, Mat.POLISHED);
                    c.put(x, WALK - 1, z, Mat.STAIR, Cell.sideOf(x, z), false);
                } else if (r > OUTER && r <= OUTER + 1 && pier) {
                    d.pave(x, z, Mat.POLISHED);
                    d.column(x, z, 0, 3, Mat.POLISHED);
                    c.put(x, 4, z, Mat.STAIR, Cell.sideOf(-x, -z), false);
                }
            }
        }
    }

    /** Two square piers and an arch; the portcullis never closed again. */
    private void gate() {
        for (int side = -1; side <= 1; side += 2) {
            int top = 9 - d.between(0, 3);
            d.box(side * (GATE + 1), 0, 15, side * (GATE + 3), top, 20, Mat.BRICK);
            for (int z = 15; z <= 20; z += 5) {
                d.column(side * (GATE + 1), z, 0, top, Mat.POLISHED);
                d.column(side * (GATE + 3), z, 0, top, Mat.POLISHED);
            }
            for (int z = 15; z <= 20; z++) {
                c.put(side * (GATE + 1), 3, z, Mat.IRON);
                c.put(side * (GATE + 1), -1, z, Mat.POLISHED);
                c.put(side * (GATE + 2), top + 1, z, z % 2 == 0 ? Mat.WALL : Mat.AIR);
            }
            c.put(side * (GATE + 1), 2, 20, Mat.RUNE);
        }
        d.open(-GATE, 0, 15, GATE, 4, 24);
        for (int x = -GATE; x <= GATE; x++) {
            for (int z = 16; z <= 19; z++) {
                c.put(x, 5, z, Mat.BRICK);
                c.put(x, 6, z, Mat.TILE);
                c.keep(x, 5, z);
            }
            int hang = d.between(0, 2) - (Math.abs(x) == GATE ? 0 : 1);
            for (int i = 0; i < hang; i++) {
                c.put(x, 4 - i, 18, Mat.BARS);
            }
        }
        for (int z = 16; z <= 19; z++) {
            c.put(-GATE, 4, z, z == 18 ? Mat.BARS : Mat.STAIR, 3, true);
            c.put(GATE, 4, z, z == 18 ? Mat.BARS : Mat.STAIR, 1, true);
        }
        steleAt(4, 23, "bastion_1");
        steleAt(-(GATE + 2), 13, "bastion_2");
        d.leaveFree(-(GATE + 2), 0, 12, 1);
    }

    private void steleAt(int x, int z, String words) {
        c.put(x, -1, z, Mat.POLISHED);
        c.put(x, 1, z, Mat.AIR);
        d.mark(Mark.of(Mark.Kind.STELE, x, 0, z, z > 20 ? 2 : 0, words));
        d.leaveFree(x, 0, z, 1);
    }

    private void knights() {
        List<int[]> places = new ArrayList<>();
        for (int i = 0; i < KNIGHTS; i++) {
            double a = Math.PI / 2 + (i + 0.5) * 2 * Math.PI / KNIGHTS;
            int x = (int) Math.round(KNIGHTS_AT * Math.cos(a));
            int z = (int) Math.round(KNIGHTS_AT * Math.sin(a));
            if (!c.solid(x, 0, z) && (z <= 11 || Math.abs(x) > 6)) {
                places.add(new int[] {x, z});
            }
        }
        // Of one, at most, only the plinth is left. Or it walked away.
        int gone = places.size() > 6 && d.chance(0.6) ? d.random.nextInt(places.size()) : -1;
        for (int i = 0; i < places.size(); i++) {
            int x = places.get(i)[0];
            int z = places.get(i)[1];
            c.put(x, 0, z, i == gone ? Mat.CHISELED : Mat.RUNE); // What each one swore, still warm under his feet.
            c.keep(x, 0, z);
            if (i == gone) {
                c.put(x, 1, z, d.debris());
                continue;
            }
            d.mark(Mark.of(d.chance(0.35) ? Mark.Kind.BROKEN_KNIGHT : Mark.Kind.KNIGHT, x, 1, z, Cell.sideOf(-x, -z)));
            c.put(x, 2, z, Mat.AIR);
            d.leaveFree(x, 0, z, 1);
        }
    }

    /** Between the knights, where no tower took their place. Whoever comes by night sees who else is in there. */
    private void braziers() {
        for (int i : new int[] {1, 3, 4, 6, 7, 9}) {
            double a = Math.PI / 2 + i * 2 * Math.PI / KNIGHTS;
            int x = (int) Math.round(KNIGHTS_AT * Math.cos(a));
            int z = (int) Math.round(KNIGHTS_AT * Math.sin(a));
            if (!c.solid(x, 0, z) && !c.solid(x, 1, z)) {
                c.put(x, -1, z, Mat.POLISHED);
                c.put(x, 0, z, Mat.BRAZIER);
                c.keep(x, 0, z);
                d.leaveFree(x, 1, z, 0);
            }
        }
    }

    /**
     * A round tower on the wall, with a door to the yard and steps along its inside to the walk and to its top. The
     * tall one still has its last floor, with whoever guards the chest; the other ends at the height of the wall.
     */
    private void tower(double angle, boolean tall, int height) {
        int cx = (int) Math.round(18 * Math.cos(angle));
        int cz = (int) Math.round(18 * Math.sin(angle));
        int top = tall ? height : WALK;
        double toYard = Math.atan2(-cz, -cx);
        for (int x = cx - 6; x <= cx + 6; x++) {
            for (int z = cz - 6; z <= cz + 6; z++) {
                double r = Math.hypot(x - cx, z - cz);
                if (r > TOWER) {
                    continue;
                }
                boolean shell = r > ROOM;
                d.pave(x, z, shell ? Mat.POLISHED : Mat.TILE);
                int crown = top + (tall ? 3 : 1) + (int) Math.round(3.4 * (d.grain.at(x / 2.8, 70, z / 2.8) - 0.55));
                for (int y = 0; y <= c.high(); y++) {
                    boolean band = y == WALK - 1 || y == top - 1 || y == 0;
                    boolean solid = shell && y <= crown;
                    c.put(x, y, z, !solid ? Mat.AIR : band ? Mat.POLISHED : Mat.BRICK);
                    if (solid && y < top - 1) {
                        c.keep(x, y, z);
                    }
                }
            }
        }
        for (int i = 0; i < 4; i++) { // Slits, away from the yard.
            double a = toYard + Math.PI + (i - 1.5) * 0.8;
            for (int far = 3; far <= 6; far++) {
                int x = cx + (int) Math.round(far * Math.cos(a));
                int z = cz + (int) Math.round(far * Math.sin(a));
                for (int y = 3 + 4 * (i % 2); y < 5 + 4 * (i % 2); y++) {
                    if (c.solid(x, y, z)) {
                        c.put(x, y, z, Mat.BARS);
                    }
                }
            }
        }
        if (tall) { // Its watch lights never went out: by night it is seen from afar.
            for (int side = 0; side < 4; side++) {
                for (int y = top - 4; y <= top - 3; y++) {
                    c.put(cx + 5 * Cell.stepX(side), y, cz + 5 * Cell.stepZ(side), Mat.FIRE);
                }
            }
        }
        double firstStep = toYard + Math.toRadians(70);
        List<Spot> steps = steps(cx, cz, firstStep, top);
        if (tall) {
            floor(cx, cz, top, steps);
        }
        doorway(cx, cz, toYard, 0);
        // Out to the walk on both sides, or to where it was.
        double along = Math.atan2(cz, cx) + Math.PI / 2;
        if (tall) {
            doorway(cx, cz, along, WALK);
            doorway(cx, cz, along + Math.PI, WALK);
        }
        // Upstairs, past where the steps come out; downstairs, across from the door.
        double corner = tall ? firstStep + top * 2 * Math.PI / 8 + Math.toRadians(80) : toYard + Math.PI;
        int bx = cx + (int) Math.round(2.6 * Math.cos(corner));
        int bz = cz + (int) Math.round(2.6 * Math.sin(corner));
        if (tall) {
            chest(bx, top, bz, cx, cz);
            d.mark(Mark.trap(cx, top, cz, TrapPlan.of(5, new TrapPlan.Group("doomforge:cinderling", 2)), false));
        } else {
            chest(bx, 0, bz, cx, cz);
            d.mark(Mark.trap(cx, 0, cz, TrapPlan.of(5, new TrapPlan.Group("doomforge:slag_sentinel", 1)), false));
        }
        d.leaveFree(cx, 0, cz, 4);
    }

    private void chest(int x, int y, int z, int cx, int cz) {
        for (int h = 0; h < 2; h++) {
            c.put(x, y + h, z, Mat.AIR);
        }
        c.fill(x, y - 1, z, Mat.POLISHED);
        c.keep(x, y - 1, z);
        d.mark(Mark.of(Mark.Kind.CHEST, x, y, z, Cell.sideOf(cx - x, cz - z), LOOT));
    }

    /** Half a block at a time around the room. Returns where they are, so that no floor is laid over them. */
    private List<Spot> steps(int cx, int cz, double from, int top) {
        List<Spot> all = new java.util.ArrayList<>();
        int halves = top * 2;
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                double r = Math.hypot(x - cx, z - cz);
                if (r > ROOM || r < 1.6) {
                    continue;
                }
                double turn = Math.atan2(z - cz, x - cx) - from;
                turn = (turn % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI) / (2 * Math.PI);
                for (int lap = 0; lap < 3; lap++) {
                    int half = (int) Math.floor((turn + lap) * 16) + 1;
                    if (half > halves) {
                        break;
                    }
                    int y = (half - 1) / 2;
                    all.add(new Spot(x, y, z));
                    if (half % 2 == 1) {
                        c.put(x, y, z, Mat.SLAB);
                        c.put(x, y - 1, z, Mat.BRICK); // Ties it to the step before, also next to a door.
                        c.keep(x, y - 1, z);
                    } else {
                        c.put(x, y, z, Mat.BRICK);
                    }
                    c.keep(x, y, z);
                }
            }
        }
        return all;
    }

    /** The last floor, all but the hole the steps come out of. */
    private void floor(int cx, int cz, int top, List<Spot> steps) {
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                int bx = x;
                int bz = z;
                boolean hole = steps.stream().anyMatch(s -> s.x() == bx && s.z() == bz && s.y() >= top - 4 && s.y() < top - 1);
                if (Math.hypot(x - cx, z - cz) <= ROOM && !hole) {
                    c.put(x, top - 1, z, Mat.TILE);
                    c.keep(x, top - 1, z);
                }
            }
        }
    }

    private void doorway(int cx, int cz, double angle, int y) {
        for (double far = 2.6; far <= 7; far += 0.4) {
            for (double aside = -0.8; aside <= 0.8; aside += 0.4) {
                int x = cx + (int) Math.round(far * Math.cos(angle) - aside * Math.sin(angle));
                int z = cz + (int) Math.round(far * Math.sin(angle) + aside * Math.cos(angle));
                double r = Math.hypot(x - cx, z - cz);
                if (r > ROOM && r <= TOWER + 1.2) {
                    for (int h = 0; h < 3; h++) {
                        if (c.get(x, y + h, z) != Cell.NOTHING) {
                            c.put(x, y + h, z, Mat.AIR);
                        }
                    }
                    if (r <= TOWER) {
                        c.fill(x, y - 1, z, Mat.POLISHED);
                        c.keep(x, y - 1, z);
                    }
                }
            }
        }
    }
}
