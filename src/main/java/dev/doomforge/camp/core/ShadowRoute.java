package dev.doomforge.camp.core;

import dev.doomforge.foe.core.Bulk;
import dev.doomforge.ruin.core.Spot;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The way to the sergeant that nobody sees, by one of the entrances: crouching but for the climbs, in full light, waiting wherever one likes
 * for the rounds to go by. Whatever any of them could notice at all, even for a moment and even somewhat earlier or later
 * than their round says, is out of bounds. So whoever plays has more room than this asks for.
 */
public final class ShadowRoute {
    /** Ticks in which somebody who crouches goes one block, with time to spare. */
    public static final int STEP = 10;
    private static final int PHASES = Round.PERIOD / STEP;
    /** Looks at them within a step. Shorter than any of their paces, so that no turn of theirs is missed. */
    private static final int LOOKS = 5;
    /** What they may be nearer, or turned further, between two of those. */
    private static final double NEARER = 0.3;
    private static final double TURNED = 4;
    /** Steps that a climb of more than one block takes. */
    private static final int CLIMB = 3;
    private static final int LONGEST = 5 * PHASES;
    /** Half blocks over the floor of the yard that it bothers to look. */
    private static final int HIGHEST = 22;
    /** Close enough for a blade. */
    private static final double STRIKES = 2;
    private static final double EYES = 1.7;
    private static final double CHEST = Bulk.chest(1.5, true);
    private static final double UPRIGHT = Bulk.chest(1.8, false);
    /** Nobody goes nearer than this to any of the others. */
    private static final double TOUCHES = 1.3;

    /** @param half height of the feet, in half blocks; @param tick when it is there, from the beginning of a round */
    public record Step(int x, int half, int z, int tick) {
        Step turned(int quarters) {
            Spot at = new Spot(x, 0, z).turned(quarters);
            return new Step(at.x(), half, at.z(), tick);
        }
    }

    private final Grounds grounds;
    private final Way way;
    private final Spot from;
    private final Round.Pose[][] poses;
    private final int reach;
    private final int side;
    /** For each cell and each look: 0 not known yet, 1 somebody sees it then, 2 nobody. */
    private final byte[] seen;
    /** The same of whoever stands there, as one does to climb. */
    private final byte[] seenUpright;
    /** The state before each one, plus one. */
    private final int[] before;

    private ShadowRoute(Grounds grounds, List<Post> posts, Way way, Spot from) {
        this.grounds = grounds;
        this.way = way;
        this.from = from;
        reach = grounds.canvas().reach();
        side = 2 * reach + 1;
        poses = new Round.Pose[posts.size()][PHASES * LOOKS];
        for (int i = 0; i < posts.size(); i++) {
            for (int look = 0; look < PHASES * LOOKS; look++) {
                poses[i][look] = posts.get(i).round().pose((long) look * STEP / LOOKS);
            }
        }
        before = new int[side * side * HIGHEST * PHASES];
        seen = new byte[before.length * LOOKS];
        seenUpright = new byte[seen.length];
    }

    /** Empty if there is none. */
    static List<Step> find(Grounds grounds, List<Post> posts, Way way, Spot from) {
        return new ShadowRoute(grounds, posts, way, from).search();
    }

    private List<Step> search() {
        List<ArrayDeque<Integer>> open = new ArrayList<>();
        for (int i = 0; i <= LONGEST + CLIMB; i++) {
            open.add(new ArrayDeque<>());
        }
        for (int phase = 0; phase < PHASES; phase++) {
            if (allowed(from.x(), 0, from.z()) && grounds.stands(from.x(), 0, from.z()) && !noticed(from.x(), 0, from.z(), phase, false)) {
                int state = state(from.x(), 0, from.z(), phase);
                before[state] = state + 1;
                open.getFirst().add(state);
            }
        }
        for (int now = 0; now < LONGEST; now++) {
            ArrayDeque<Integer> here = open.get(now);
            while (!here.isEmpty()) {
                int state = here.poll();
                int phase = state % PHASES;
                int cell = state / PHASES;
                int x = cell % side - reach;
                int z = cell / side % side - reach;
                int h = cell / side / side;
                if (arrived(x, h, z, phase)) {
                    return trace(state);
                }
                go(open, state, now, x, h, z, 1, x, h, z, phase);
                for (int i = 0; i < 4; i++) {
                    int tx = x + (i == 0 ? 1 : i == 1 ? -1 : 0);
                    int tz = z + (i == 2 ? 1 : i == 3 ? -1 : 0);
                    for (int th = Math.max(0, h - Grounds.DROPS_SOFTLY); th <= Math.min(HIGHEST - 1, h + Grounds.CLIMBS); th++) {
                        if (allowed(tx, th, tz) && grounds.stands(tx, th, tz) && grounds.passes(x, h, z, tx, th, tz)) {
                            go(open, state, now, x, h, z, th - h > Grounds.JUMPS ? CLIMB : 1, tx, th, tz, phase);
                        }
                    }
                }
            }
        }
        return List.of();
    }

    private void go(List<ArrayDeque<Integer>> open, int state, int now, int x, int h, int z, int steps, int tx, int th, int tz, int phase) {
        int next = state(tx, th, tz, (phase + steps) % PHASES);
        if (before[next] != 0) {
            return;
        }
        for (int i = 1; i <= steps; i++) {
            if (noticed(tx, th, tz, (phase + i) % PHASES, steps > 1) || steps > 1 && noticed(x, h, z, (phase + i) % PHASES, true)) {
                return;
            }
        }
        before[next] = state + 1;
        open.get(now + steps).add(next);
    }

    private List<Step> trace(int last) {
        List<int[]> back = new ArrayList<>();
        int state = last;
        while (true) {
            back.add(new int[] {state / PHASES, state % PHASES});
            int previous = before[state] - 1;
            if (previous == state) {
                break;
            }
            state = previous;
        }
        Collections.reverse(back);
        List<Step> steps = new ArrayList<>();
        int tick = back.getFirst()[1] * STEP;
        int phase = back.getFirst()[1];
        for (int[] at : back) {
            tick += Math.floorMod(at[1] - phase, PHASES) * STEP;
            phase = at[1];
            steps.add(new Step(at[0] % side - reach, at[0] / side / side, at[0] / side % side - reach, tick));
        }
        return steps;
    }

    private int state(int x, int h, int z, int phase) {
        return (((h * side) + z + reach) * side + x + reach) * PHASES + phase;
    }

    /** Which entrance is being tried: from outside, only by it. */
    private boolean allowed(int x, int h, int z) {
        if (Math.abs(x) > reach || Math.abs(z) > reach) {
            return false;
        }
        double r = Math.hypot(x, z);
        boolean gate = Math.abs(x) <= 7 && z > 14;
        return way == Way.GATE ? r < CampPlan.INNER || gate && h <= 2 : !gate && (r <= CampPlan.OUTER || Math.hypot(x - from.x(), z - from.z()) <= 8);
    }

    private boolean arrived(int x, int h, int z, int phase) {
        Round.Pose at = poses[poses.length - 1][phase * LOOKS];
        return h <= 1 && Math.hypot(x - at.x(), z - at.z()) <= STRIKES;
    }

    /** At that moment, or up to a step before or after. */
    private boolean noticed(int x, int h, int z, int phase, boolean upright) {
        for (int look = (phase - 1) * LOOKS; look <= (phase + 1) * LOOKS; look++) {
            if (seen(x, h, z, Math.floorMod(look, PHASES * LOOKS), upright)) {
                return true;
            }
        }
        return false;
    }

    private boolean seen(int x, int h, int z, int look, boolean upright) {
        byte[] known = upright ? seenUpright : seen;
        int at = state(x, h, z, 0) * LOOKS + look;
        if (known[at] == 0) {
            known[at] = (byte) (Arrays.stream(poses).anyMatch(of -> sees(of[look], x, h / 2.0, z, upright)) ? 1 : 2);
        }
        return known[at] == 1;
    }

    private boolean sees(Round.Pose who, int x, double y, int z, boolean upright) {
        double chest = upright ? UPRIGHT : CHEST;
        double dx = x - who.x();
        double dz = z - who.z();
        double flat = Math.hypot(dx, dz);
        double up = y + chest - who.y() - EYES;
        if (flat < TOUCHES && Math.abs(y - who.y()) < 2) {
            return true;
        }
        double turn = Math.toDegrees(Math.atan2(dz, dx) - Math.atan2(who.lookZ(), who.lookX()));
        double bulk = Bulk.of((upright ? Bulk.Posture.STANDING : Bulk.Posture.CROUCHING).share(), Math.max(Bulk.angle(turn - TURNED), Bulk.angle(turn + TURNED)), Bulk.height(Math.toDegrees(Math.atan2(up, flat))));
        return Bulk.apparent(Math.max(0, Math.sqrt(flat * flat + up * up) - NEARER), bulk) <= Bulk.FARTHEST
                && grounds.sees(who.x() + 0.5, who.y() + EYES, who.z() + 0.5, x + 0.5, y + chest, z + 0.5);
    }
}
