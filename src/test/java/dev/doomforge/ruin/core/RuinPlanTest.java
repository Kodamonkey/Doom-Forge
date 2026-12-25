package dev.doomforge.ruin.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RuinPlanTest {
    private static final int SEEDS = 120;

    private interface Look {
        void at(RuinPlan plan, String what);
    }

    private static void each(RuinKind kind, Look look) {
        for (long seed = 1; seed <= SEEDS; seed++) {
            look.at(RuinPlan.draw(kind, seed * 7919, (int) seed), kind + " with seed " + seed * 7919);
        }
    }

    /** Where somebody who arrives stands: outside, in front of the entrance. */
    private static Climb arriving(RuinPlan plan, int quarters) {
        Spot door = new Spot(0, 0, plan.kind().reach() - 1);
        while (plan.canvas().solid(door.turned(quarters).x(), 0, door.turned(quarters).z())) {
            door = new Spot(door.x() + 1, 0, door.z());
        }
        return new Climb(plan.canvas(), door.turned(quarters));
    }

    @Test void theSameSeedDrawsTheSame() {
        for (RuinKind kind : RuinKind.values()) {
            RuinPlan a = RuinPlan.draw(kind, 42, 1);
            RuinPlan b = RuinPlan.draw(kind, 42, 1);
            assertEquals(a.marks(), b.marks());
            assertEquals(a.stage(), b.stage());
            assertEquals(print(a), print(b));
        }
    }

    @Test void noTwoAreAlike() {
        for (RuinKind kind : RuinKind.values()) {
            Set<String> seen = new HashSet<>();
            each(kind, (plan, what) -> assertTrue(seen.add(print(plan)), what));
        }
    }

    private static String print(RuinPlan plan) {
        Canvas c = plan.canvas();
        StringBuilder out = new StringBuilder();
        for (int y = c.low(); y <= c.high(); y++) {
            for (int x = -c.reach(); x <= c.reach(); x++) {
                for (int z = -c.reach(); z <= c.reach(); z++) {
                    out.append((char) (c.get(x, y, z) + 1));
                }
            }
        }
        return out.toString();
    }

    /** The rule of the veiled tower and of all the rest: walking and plain jumps are enough to touch everything. */
    @Test void everythingIsReachedWithoutTheTree() {
        for (RuinKind kind : RuinKind.values()) {
            for (long seed = 1; seed <= SEEDS; seed++) {
                RuinPlan plan = RuinPlan.draw(kind, seed * 7919, (int) seed);
                Climb climb = arriving(plan, (int) seed);
                for (Mark mark : plan.marks()) {
                    if (mark.kind() != Mark.Kind.KNIGHT && mark.kind() != Mark.Kind.BROKEN_KNIGHT) {
                        assertTrue(climb.reaches(mark.x(), mark.y(), mark.z()) || climb.reachesBeside(mark.x(), mark.y(), mark.z()),
                                kind + " with seed " + seed * 7919 + ": " + mark);
                    }
                }
            }
        }
    }

    @Test void nothingHangsInTheAir() {
        for (RuinKind kind : RuinKind.values()) {
            each(kind, (plan, what) -> {
                Canvas before = plan.canvas();
                String as = print(plan);
                before.settle();
                assertEquals(as, print(plan), what);
            });
        }
    }

    /** What is inside of a block, or over nothing, would be lost or would float. */
    @Test void whatItHoldsStandsOnItsFloor() {
        for (RuinKind kind : RuinKind.values()) {
            each(kind, (plan, what) -> {
                Canvas c = plan.canvas();
                Set<Spot> taken = new HashSet<>();
                for (Mark m : plan.marks()) {
                    assertFalse(c.solid(m.x(), m.y(), m.z()), what + ": inside a block, " + m);
                    assertEquals(Mat.Shape.FULL, c.mat(m.x(), m.y() - 1, m.z()).shape(), what + ": on nothing firm, " + m);
                    assertTrue(taken.add(new Spot(m.x(), m.y(), m.z())), what + ": two in one place, " + m);
                    if (m.kind() == Mark.Kind.STELE || m.kind() == Mark.Kind.KNIGHT || m.kind() == Mark.Kind.BROKEN_KNIGHT
                            || m.kind() == Mark.Kind.CHEST) {
                        assertFalse(c.solid(m.x(), m.y() + 1, m.z()), what + ": no room over it, " + m);
                    }
                }
            });
        }
    }

    @Test void aForgeHasItsHearthUnderTheSky() {
        each(RuinKind.FALLEN_FORGE, (plan, what) -> {
            assertEquals(1, plan.marks(Mark.Kind.FORGE).size(), what);
            assertEquals(1, plan.marks(Mark.Kind.CHEST).size(), what);
            assertEquals(1, plan.marks(Mark.Kind.STELE).size(), what);
            assertTrue(plan.marks(Mark.Kind.TRAP).isEmpty(), what + ": nobody sleeps next to where one rests");
            Mark forge = plan.marks(Mark.Kind.FORGE).getFirst();
            int over = 0;
            for (int y = forge.y() + 1; y <= plan.canvas().high(); y++) {
                over += plan.canvas().solid(forge.x(), y, forge.z()) ? 1 : 0;
                assertFalse(y < 9 && over > 0, what + ": its smoke cannot get out");
            }
            assertTrue(over <= 3, what + ": more than the iron of a dome over it");
        });
    }

    private static int count(RuinPlan plan, Mat mat) {
        Canvas c = plan.canvas();
        int count = 0;
        for (int y = c.low(); y <= c.high(); y++) {
            for (int x = -c.reach(); x <= c.reach(); x++) {
                for (int z = -c.reach(); z <= c.reach(); z++) {
                    count += c.mat(x, y, z) == mat ? 1 : 0;
                }
            }
        }
        return count;
    }

    @Test void somethingStillBurnsByNight() {
        each(RuinKind.FALLEN_BASTION, (plan, what) -> {
            assertTrue(count(plan, Mat.BRAZIER) >= 2, what);
            assertEquals(8, count(plan, Mat.FIRE), what);
        });
        each(RuinKind.FALLEN_FORGE, (plan, what) -> assertTrue(count(plan, Mat.BRAZIER) == 2 || count(plan, Mat.FIRE) == 9,
                what + ": " + count(plan, Mat.FIRE)));
    }

    @Test void aBastionHasItsGuardianAndItsKnights() {
        each(RuinKind.FALLEN_BASTION, (plan, what) -> {
            guarded(plan, what, "doomforge:oren");
            assertTrue(plan.marks(Mark.Kind.KNIGHT).size() + plan.marks(Mark.Kind.BROKEN_KNIGHT).size() >= 6, what);
            assertEquals(2, plan.marks(Mark.Kind.STELE).size(), what);
            clearFloor(plan, what, 9);
        });
    }

    @Test void aTowerHasItsGuardianAndHerPillars() {
        each(RuinKind.VEILED_TOWER, (plan, what) -> {
            guarded(plan, what, "doomforge:ysra");
            Stage stage = plan.stage().orElseThrow();
            assertEquals(34, stage.centre().y(), what);
            assertEquals(5, stage.pillars().size(), what);
            for (Spot p : stage.pillars()) {
                assertTrue(plan.canvas().solid(p.x(), p.y(), p.z()), what + ": no pillar at " + p);
            }
            clearFloor(plan, what, 5);
        });
    }

    private static void guarded(RuinPlan plan, String what, String who) {
        var bosses = plan.marks(Mark.Kind.TRAP).stream().filter(Mark::boss).toList();
        assertEquals(1, bosses.size(), what);
        assertEquals(who, bosses.getFirst().trap().groups().getFirst().kind(), what);
        assertTrue(plan.stage().isPresent(), what);
    }

    /** Where it fights nothing trips anybody. */
    private static void clearFloor(RuinPlan plan, String what, int radius) {
        Spot centre = plan.stage().orElseThrow().centre();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (Math.hypot(x, z) <= radius) {
                    assertTrue(plan.canvas().solid(centre.x() + x, centre.y() - 1, centre.z() + z), what + ": a hole at " + x + ", " + z);
                    assertFalse(plan.canvas().solid(centre.x() + x, centre.y(), centre.z() + z), what + ": a block at " + x + ", " + z);
                    assertFalse(plan.canvas().solid(centre.x() + x, centre.y() + 1, centre.z() + z), what + ": a block at " + x + ", " + z);
                }
            }
        }
    }

    @Test void aHollowHasOneHeart() {
        each(RuinKind.HEART_HOLLOW, (plan, what) -> assertEquals(1, plan.marks(Mark.Kind.HEART).size(), what));
    }

    @Test void nothingIsDrawnOutOfItsPaper() {
        for (RuinKind kind : RuinKind.values()) {
            each(kind, (plan, what) -> {
                for (Mark m : plan.marks()) {
                    assertTrue(Math.abs(m.x()) <= kind.reach() && Math.abs(m.z()) <= kind.reach()
                            && m.y() > kind.low() && m.y() < kind.high(), what + ": " + m);
                }
            });
        }
    }
}
