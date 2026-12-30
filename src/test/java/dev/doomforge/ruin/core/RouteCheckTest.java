package dev.doomforge.ruin.core;

import static dev.doomforge.mobility.core.MobilityMove.*;
import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.SmoothZones;
import dev.doomforge.ruin.core.RouteCheck.Margin;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class RouteCheckTest {
    private static final int SEEDS = 2000;
    private static final Set<MobilityMove> HANDS = Set.of(LEDGE, VAULT);

    /** A floor, and from x = 1 on another one so many half blocks higher. */
    private static Canvas step(int halves) {
        Canvas c = new Canvas(8, -2, 16);
        for (int x = -8; x <= 8; x++) {
            for (int z = -8; z <= 8; z++) {
                c.put(x, -1, z, Mat.BRICK);
                for (int y = 0; x > 0 && y < halves / 2; y++) {
                    c.put(x, y, z, Mat.BRICK);
                }
                if (x > 0 && halves % 2 == 1) {
                    c.put(x, halves / 2, z, Mat.SLAB);
                }
            }
        }
        return c;
    }

    private static boolean up(int halves, Margin margin, boolean fight, MobilityMove... moves) {
        return new RouteCheck(step(halves), new Spot(-3, 0, 0)).with(margin).reaches(Set.of(moves), fight).reaches(3, halves / 2, 0);
    }

    private static int highest(Margin margin, MobilityMove... moves) {
        int most = 0;
        for (int halves = 1; halves <= 16; halves++) {
            most = up(halves, margin, false, moves) ? halves : most;
        }
        return most;
    }

    @Test void theHeightsToDesignWith() {
        assertEquals(2, highest(Margin.COMFORTABLE));
        assertEquals(4, highest(Margin.COMFORTABLE, DOUBLE_JUMP));
        assertEquals(6, highest(Margin.COMFORTABLE, LEDGE));
        assertEquals(8, highest(Margin.COMFORTABLE, LEDGE, DOUBLE_JUMP));
        assertEquals(10, highest(Margin.COMFORTABLE, LEDGE, DOUBLE_JUMP, WALL_JUMP));
        assertEquals(3, highest(Margin.COMFORTABLE, VAULT));
    }

    @Test void theHeightsThatNothingPasses() {
        assertEquals(6, highest(Margin.FARTHEST, LEDGE), "3.15 blocks");
        assertEquals(8, highest(Margin.FARTHEST, LEDGE, DOUBLE_JUMP), "4.40 blocks");
        assertEquals(11, highest(Margin.FARTHEST, LEDGE, DOUBLE_JUMP, WALL_JUMP), "5.77 blocks");
    }

    @Test void aSmoothEdgeHoldsNobody() {
        RouteCheck check = new RouteCheck(step(6), new Spot(-3, 0, 0)).smooth((x, y, z) -> y >= 3);
        assertFalse(check.reaches(Set.of(LEDGE), false).reaches(3, 3, 0));
        RouteCheck lower = new RouteCheck(step(5), new Spot(-3, 0, 0)).smooth((x, y, z) -> y >= 3);
        assertTrue(lower.reaches(Set.of(LEDGE), false).reaches(3, 2, 0));
        RouteCheck low = new RouteCheck(step(3), new Spot(-3, 0, 0)).smooth((x, y, z) -> true);
        assertTrue(low.reaches(Set.of(VAULT), false).reaches(3, 1, 0), "no veil stops a leg");
    }

    /** Nine floors, each two blocks over the one before: eight double jumps. */
    @Test void inAFightOneBarHasToBeEnough() {
        Canvas c = new Canvas(10, -2, 24);
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                int floor = Math.max(0, Math.min(8, x + 4)) * 2;
                for (int y = -1; y < floor; y++) {
                    c.put(x, y, z, Mat.BRICK);
                }
            }
        }
        RouteCheck check = new RouteCheck(c, new Spot(-6, 0, 0));
        assertTrue(check.reaches(Set.of(DOUBLE_JUMP), false).reaches(6, 16, 0));
        Climb fight = check.reaches(Set.of(DOUBLE_JUMP), true);
        assertTrue(fight.reaches(3, 14, 0), "seven times 2 of 15");
        assertFalse(fight.reaches(6, 16, 0));
    }

    @Test void withoutMovesItIsClimb() {
        for (long seed = 1; seed <= 20; seed++) {
            RuinPlan plan = RuinPlan.draw(RuinKind.VEILED_TOWER, seed, 0);
            Spot door = new Spot(0, 0, plan.kind().reach() - 1);
            Climb plain = new Climb(plan.canvas(), door);
            Climb same = new RouteCheck(plan.canvas(), door).reaches(Set.of(), true);
            for (Mark mark : plan.marks()) {
                assertEquals(plain.reaches(mark.x(), mark.y(), mark.z()), same.reaches(mark.x(), mark.y(), mark.z()));
            }
        }
    }

    private static boolean top(Climb climb) {
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                if (climb.reaches(x, VeiledTower.TOP, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The hands open no way to Ysra up the outside of her tower. Inside, plain jumps already take anybody there. The hands
     * are believed more than they can do, and what one could do before, both less and more.
     */
    @Test void noNewWayToYsra() {
        List<Set<MobilityMove>> before = List.of(Set.of(), Set.of(DOUBLE_JUMP), Set.of(DOUBLE_JUMP, WALL_JUMP));
        List<String> found = LongStream.rangeClosed(1, SEEDS).parallel().boxed().<String>mapMulti((seed, out) -> {
            Canvas canvas = RuinPlan.draw(RuinKind.VEILED_TOWER, seed * 7919, 0).canvas();
            SmoothZones zones = new SmoothZones(List.of(SmoothZones.tower(0.5, 0, 0.5)));
            RouteCheck outside = new RouteCheck(canvas, new Spot(0, 0, RuinKind.VEILED_TOWER.reach() - 1)).smooth(zones::smooth)
                    .without((x, y, z) -> y < VeiledTower.TOP && Math.hypot(x - 0.5, z - 0.5) <= 6.4);
            for (Margin margin : Margin.values()) {
                for (Set<MobilityMove> set : before) {
                    Set<MobilityMove> more = new HashSet<>(set);
                    more.addAll(HANDS);
                    if (margin == Margin.COMFORTABLE && seed % 10 != 0 || !top(outside.with(margin).reaches(more, false))) {
                        continue; // What peace does not let through, a fight does not either.
                    }
                    for (boolean fight : new boolean[] {false, true}) {
                        if (top(outside.with(margin).reaches(more, fight)) && !top(outside.with(margin).reaches(set, fight))) {
                            out.accept("seed " + seed * 7919 + ", " + set + ", " + margin + (fight ? ", in a fight" : ""));
                        }
                    }
                }
            }
        }).toList();
        assertEquals(new ArrayList<String>(), found);
    }

    /** The proof is only worth something if it says no when it has to. The holes in the stair ask for the double jump too. */
    @Test void withoutTheVeilsThereWouldBeOne() {
        int ways = 0;
        for (long seed = 1; seed <= 20; seed++) {
            RouteCheck outside = new RouteCheck(RuinPlan.draw(RuinKind.VEILED_TOWER, seed * 7919, 0).canvas(),
                    new Spot(0, 0, RuinKind.VEILED_TOWER.reach() - 1))
                    .without((x, y, z) -> y < VeiledTower.TOP && Math.hypot(x - 0.5, z - 0.5) <= 6.4);
            RouteCheck most = outside.with(Margin.FARTHEST);
            ways += top(most.reaches(Set.of(DOUBLE_JUMP, LEDGE), false)) && !top(most.reaches(Set.of(DOUBLE_JUMP), false)) ? 1 : 0;
        }
        assertTrue(ways > 3, "ways: " + ways);
    }
}
