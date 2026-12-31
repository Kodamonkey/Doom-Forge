package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The trail of ash: forty ticks, seven blocks and three deaths. */
class SilentTrailTest {
    private final SilentTrail trail = new SilentTrail();

    @Test void itIsClosedUntilSomebodyDies() {
        assertFalse(trail.open(1000, 0));
        assertFalse(trail.lately(1000));
    }

    @Test void fortyTicksForTheNextOne() {
        assertEquals(1, trail.killed(100));
        assertTrue(trail.open(100, 0));
        assertTrue(trail.open(140, 0));
        assertFalse(trail.open(141, 0));
        assertTrue(trail.open(143, 3), "whoever hears of it late counts from later");
    }

    @Test void eachDeathOpensItAgainUpToThree() {
        assertEquals(1, trail.killed(100));
        assertEquals(2, trail.killed(130));
        assertTrue(trail.open(170, 0));
        assertEquals(3, trail.killed(170));
        assertFalse(trail.open(171, 0), "three in all");
        assertEquals(1, trail.killed(175), "whoever is walked up to begins another");
    }

    @Test void aFlightThatBeganInTimeStillCounts() {
        trail.killed(100);
        trail.flies(139);
        assertEquals(2, trail.killed(147));
    }

    @Test void tooLateItIsTheFirstOfAnother() {
        trail.killed(100);
        assertEquals(1, trail.killed(200));
    }

    @Test void theClientIsToldWhichOneItWas() {
        trail.told(3, 100);
        assertFalse(trail.open(101, 0));
        trail.told(2, 200);
        assertTrue(trail.open(240, 0));
    }

    /** At 1.1 blocks a tick, up to the body. */
    @ParameterizedTest
    @CsvSource({"3, 4", "5.3, 4", "5.4, 5", "7, 6", "10.6, 9"})
    void itLandsAsItArrives(double away, int ticks) {
        assertEquals(ticks, SilentTrail.ticks(away));
    }

    @Test void beingSeenIsWorthSomethingForHalfAMinuteAndOnce() {
        trail.killed(100);
        assertTrue(trail.lately(700));
        assertFalse(trail.lately(701));
        trail.killed(1000);
        assertTrue(trail.seen(1010));
        assertFalse(trail.seen(1011));
    }

    /** Up first, so as not to run into the edge of what they stand on; down at the end, for the same reason. */
    @Test void theWayGoesRoundTheEdge() {
        assertEquals(1, SilentTrail.height(3, 0.5), 1e-9);
        assertTrue(SilentTrail.height(3, 0.25) > 0.4);
        assertEquals(0, SilentTrail.height(-8, 0.3), 1e-9);
        assertEquals(1, SilentTrail.height(-8, 1), 1e-9);
        assertTrue(SilentTrail.height(-8, 0.6) < 0.5);
    }

    @Test void theContactOfTheStrikeWaitsForTheFlight() {
        ComboState combo = new ComboState();
        ComboTuning t = ComboTuning.defaults();
        combo.reachesIn(6);
        combo.press(100, 1, StrikeOrder.of(Move.SILENT), java.util.Set.of(), MoveTable.SWORD, t, false);
        assertEquals(6, combo.hit().impactTick());
        assertEquals(11, combo.hit().durationTicks());
        for (long now = 100; now < 106; now++) {
            assertTrue(combo.tick(now, java.util.Set.of(), t, false).stream().noneMatch(e -> e.type() == ComboEvent.Type.IMPACT));
        }
        assertTrue(combo.tick(106, java.util.Set.of(), t, false).stream().anyMatch(e -> e.type() == ComboEvent.Type.IMPACT));
    }

    @Test void afterTheContactAnotherClickCutsIt() {
        ComboState combo = new ComboState();
        ComboTuning t = ComboTuning.defaults();
        combo.press(100, 1, StrikeOrder.of(Move.SILENT), java.util.Set.of(), MoveTable.SWORD, t, false);
        combo.press(102, 2, StrikeOrder.of(Move.SILENT), java.util.Set.of(), MoveTable.SWORD, t, false);
        for (long now = 100; now < 105; now++) {
            combo.tick(now, java.util.Set.of(), t, false);
            assertEquals(1, combo.activeSeq());
        }
        combo.tick(105, java.util.Set.of(), t, false);
        assertEquals(2, combo.activeSeq());
        assertEquals(105, combo.hitStart());
    }
}
