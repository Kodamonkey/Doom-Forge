package dev.doomforge.folk.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/** Where a neighbour may go and where they may stay: never far from their post, and never where others have to pass. */
public final class Footing {
    /** As far from their post as they ever go by themselves, in blocks. */
    public static final int REACH = 6;
    /** How far from somebody is out of their way. */
    private static final double ROOM = 2;
    /** What ending where somebody looks, or where they will come out, costs in blocks. */
    private static final double IN_THEIR_WAY = 3;
    private static final double STEP = 0.25;
    private static final double HALF_BODY = 0.3;
    private static final int[] SAME_UP_DOWN = {0, 1, -1};
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private Footing() {
    }

    /** One block wide, or a gate: whoever stays there is in the way. */
    public static boolean narrow(Ground ground, Cell cell) {
        return ground.gate(cell) || shut(ground, cell, 1, 0) && shut(ground, cell, -1, 0)
                || shut(ground, cell, 0, 1) && shut(ground, cell, 0, -1);
    }

    /** Where whoever comes out of a passage or a door sets foot, also if the door is shut now. */
    private static boolean mouth(Ground ground, Cell cell) {
        for (int[] side : SIDES) {
            if (ground.gate(cell.to(side[0], 0, side[1]))) {
                return true;
            }
            Cell at = cell;
            for (int i = 0; i < 2 && (at = next(ground, at, side[0], side[1])) != null; i++) {
                if (narrow(ground, at)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean shut(Ground ground, Cell cell, int dx, int dz) { return next(ground, cell, dx, dz) == null; }

    /**
     * Where they work: the post itself, unless it is in the way and there is another place near it to which one can walk. If
     * nobody can be at the post, the nearest place there is.
     */
    public static Optional<Cell> near(Ground ground, Cell post) {
        if (ground.stands(post)) {
            List<Cell> way = narrow(ground, post)
                    ? search(ground, post, cell -> cell.apart(post) <= REACH, cell -> !narrow(ground, cell), cell -> 0) : List.of();
            return Optional.of(way.isEmpty() ? post : way.getLast());
        }
        List<Cell> all = new ArrayList<>();
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                for (int y : SAME_UP_DOWN) {
                    Cell cell = post.to(x, y, z);
                    if (cell.apart(post) <= REACH && ground.stands(cell) && !narrow(ground, cell)) {
                        all.add(cell);
                    }
                }
            }
        }
        return all.stream().min(Comparator.comparingDouble(post::apart));
    }

    /**
     * The way to somewhere out of the way of a player, cell by cell and without the one where they are. Empty if there is
     * none: then they are walked through.
     *
     * @param lookX where the player looks, as seen from above; also {@code lookZ}
     */
    public static List<Cell> aside(Ground ground, Cell me, double playerX, double playerZ, double lookX, double lookZ, Cell post) {
        double look = Math.max(1e-6, Math.hypot(lookX, lookZ));
        return search(ground, me, cell -> cell.apart(post) <= REACH,
                cell -> cell.apart(playerX, playerZ) >= ROOM && !ground.taken(cell) && !narrow(ground, cell),
                cell -> {
                    double x = cell.x() + 0.5 - playerX;
                    double z = cell.z() + 0.5 - playerZ;
                    double ahead = (x * lookX + z * lookZ) / look / Math.max(1e-6, Math.hypot(x, z));
                    return (ahead > 0.75 ? IN_THEIR_WAY : 0) + (mouth(ground, cell) ? IN_THEIR_WAY : 0);
                });
    }

    /** The way to somewhere, or empty if there is none within so many blocks of where they are. */
    public static List<Cell> to(Ground ground, Cell me, Cell goal, int within) {
        return search(ground, me, cell -> cell.apart(me) <= within, goal::equals, cell -> 0);
    }

    /**
     * The cheapest way: what it costs is its length and, at its end, whatever that place costs.
     *
     * @param extra never less than 0
     */
    private static List<Cell> search(Ground ground, Cell from, Predicate<Cell> allowed, Predicate<Cell> good, ToDoubleFunction<Cell> extra) {
        record Mark(Cell cell, double cost, boolean ends) {
        }
        Map<Cell, Double> best = new HashMap<>();
        Map<Cell, Cell> before = new HashMap<>();
        PriorityQueue<Mark> open = new PriorityQueue<>(Comparator.comparingDouble(Mark::cost));
        open.add(new Mark(from, 0, false));
        best.put(from, 0.0);
        while (!open.isEmpty()) {
            Mark mark = open.poll();
            Cell cell = mark.cell;
            if (mark.ends) {
                LinkedList<Cell> way = new LinkedList<>();
                for (Cell at = cell; !at.equals(from); at = before.get(at)) {
                    way.addFirst(at);
                }
                return way;
            }
            if (mark.cost > best.get(cell)) {
                continue;
            }
            if (good.test(cell) && !cell.equals(from)) {
                open.add(new Mark(cell, mark.cost + extra.applyAsDouble(cell), true));
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    Cell next = dx == 0 && dz == 0 ? null : next(ground, cell, dx, dz);
                    if (next == null || !allowed.test(next)) {
                        continue;
                    }
                    double cost = mark.cost + Math.hypot(dx, dz);
                    if (cost < best.getOrDefault(next, Double.POSITIVE_INFINITY)) {
                        best.put(next, cost);
                        before.put(next, cell);
                        open.add(new Mark(next, cost, false));
                    }
                }
            }
        }
        return List.of();
    }

    /** The cell on that side, a step higher or lower at most; null if a body cannot go there. */
    private static Cell next(Ground ground, Cell cell, int dx, int dz) {
        if (dx != 0 && dz != 0 && (next(ground, cell, dx, 0) == null || next(ground, cell, 0, dz) == null)) {
            return null; // Its shoulders would go through the corner.
        }
        for (int dy : SAME_UP_DOWN) {
            Cell side = cell.to(dx, dy, dz);
            if (ground.stands(side)) {
                return side;
            }
        }
        return null;
    }

    /** How many of these blocks they can go in a straight line without looking, from exactly here and on the same level. */
    public static double back(Ground ground, double x, int y, double z, double dx, double dz, double far) {
        double can = 0;
        for (double at = STEP; at <= far; at += STEP) {
            if (!ground.stands(new Cell((int) Math.floor(x + dx * (at + HALF_BODY)), y, (int) Math.floor(z + dz * (at + HALF_BODY))))) {
                return can;
            }
            can = at;
        }
        return can;
    }
}
