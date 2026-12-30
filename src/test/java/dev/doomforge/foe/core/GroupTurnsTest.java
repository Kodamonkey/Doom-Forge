package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.GroupTurns.Tuning;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GroupTurnsTest {
    private static final Tuning TWO = new Tuning(2, 15, 40, 60);

    private final GroupTurns turns = new GroupTurns();

    /** Everybody asks from {@code from} to {@code to}, standing at these distances. */
    private void ask(int from, int to, double... distances) {
        for (int now = from; now <= to; now++) {
            for (int id = 0; id < distances.length; id++) {
                turns.ask(id, distances[id], id * 40, distances[id] < 2.3, now, TWO);
            }
        }
    }

    @Test
    void theNearestGetTheTurns() {
        ask(0, 3, 5, 2, 4, 3);
        assertEquals(Set.of(1, 3), new HashSet<>(turns.holders()));
        assertTrue(turns.mustWait(0, 3));
        assertFalse(turns.mustWait(1, 3));
    }

    @Test
    void whoeverDoesNotAskIsNotWaiting() {
        ask(0, 3, 5, 2, 4, 3);
        assertFalse(turns.mustWait(7, 3));
        assertFalse(turns.mustWait(0, 20));
        assertFalse(turns.holds(1, 20));
    }

    @Test
    void aloneItGetsOneAtOnce() {
        ask(0, 2, 5);
        assertTrue(turns.holds(0));
    }

    @Test
    void whoeverAttackedLetsTheOthersGoFirst() {
        ask(0, 3, 2, 2.1, 4);
        turns.release(0, 3, 40);
        ask(4, 6, 2, 2.1, 4);
        assertEquals(Set.of(1, 2), new HashSet<>(turns.holders()));
    }

    /** Those that have just attacked stay the nearest: without counting the wait, the ones outside never got in. */
    @Test
    void nobodyIsLeftOut() {
        double[] distances = {2, 2.1, 2.4, 3.6, 4.5, 4.8};
        int[] since = new int[distances.length];
        Set<Integer> attacked = new HashSet<>();
        for (int now = 0; now < 300; now++) {
            ask(now, now, distances);
            for (int id = 0; id < distances.length; id++) {
                since[id] = turns.holds(id) ? since[id] + 1 : 0;
                if (since[id] > 45) { // It arrives, warns, strikes and recovers.
                    attacked.add(id);
                    turns.release(id, now, 40);
                }
            }
        }
        assertEquals(6, attacked.size());
    }

    @Test
    void aloneItNeedNotRest() {
        ask(0, 3, 2);
        turns.release(0, 3, 40);
        ask(4, 5, 2);
        assertTrue(turns.holds(0));
    }

    @Test
    void whoeverStopsAskingLosesIt() {
        ask(0, 3, 2, 2.1, 4);
        for (int now = 4; now < 14; now++) {
            turns.ask(1, 2.1, 0, true, now, TWO);
            turns.ask(2, 4, 0, false, now, TWO);
        }
        assertEquals(Set.of(1, 2), new HashSet<>(turns.holders()));
    }

    @Test
    void whoeverIsTooFarLosesIt() {
        ask(0, 3, 3, 3, 4);
        ask(4, 6, 11, 3, 4);
        assertEquals(Set.of(1, 2), new HashSet<>(turns.holders()));
    }

    @Test
    void whoeverTakesTooLongToArriveLosesIt() {
        ask(0, 70, 3, 2, 4);
        assertFalse(turns.holds(0));
        assertTrue(turns.holds(1), "it is within reach, waiting for its moment");
        assertTrue(turns.holds(2));
    }

    @Test
    void allEndUpAttacking() {
        Set<Integer> attacked = new HashSet<>();
        double[] at = {2, 3, 3.5, 4, 4.5, 5};
        for (int now = 0; now < 400; now++) {
            for (int id = 0; id < at.length; id++) {
                if (turns.ask(id, at[id], id * 60, false, now, TWO)) {
                    attacked.add(id);
                    if (now % 30 == 29) turns.release(id, now, 40);
                }
            }
            assertTrue(turns.holders().size() <= 2);
        }
        assertEquals(6, attacked.size());
    }

    @Test
    void aRivalAlwaysHasOneAndTheOthersShareTheRest() {
        for (int now = 0; now < 10; now++) {
            turns.claim(9, 5, 0, now, TWO);
            turns.ask(1, 2, 0, true, now, TWO);
            turns.ask(2, 3, 0, false, now, TWO);
        }
        assertEquals(Set.of(9, 1), new HashSet<>(turns.holders()));
    }

    @Test
    void blowsOfDifferentAttackersKeepApart() {
        turns.started(1, 100, 100);
        assertFalse(turns.fits(2, 114, 114, 15));
        assertTrue(turns.fits(2, 115, 115, 15));
        assertFalse(turns.fits(2, 86, 96, 15));
        assertTrue(turns.fits(1, 105, 105, 15), "its own do not count");
    }

    @Test
    void aBlowThatWasCutLeavesRoom() {
        turns.started(1, 100, 110);
        turns.cut(1, 95);
        assertTrue(turns.fits(2, 100, 100, 15));
        turns.started(1, 100, 110);
        turns.cut(1, 102);
        assertFalse(turns.fits(2, 116, 116, 15));
        assertTrue(turns.fits(2, 117, 117, 15));
    }

    @Test
    void theOnesWaitingKnowTheirPlace() {
        ask(0, 3, 2, 2.1, 5, 4, 6);
        assertEquals(1, turns.rank(2));
        assertEquals(0, turns.rank(3));
        assertEquals(2, turns.rank(4));
    }

    @Test
    void theySpreadOut() {
        for (int now = 0; now < 3; now++) {
            turns.ask(1, 4, 10, false, now, TWO);
            turns.ask(2, 4, -10, false, now, TWO);
            turns.ask(3, 4, 175, false, now, TWO);
            turns.ask(4, 4, -175, false, now, TWO);
        }
        assertEquals(1, turns.away(1, 45));
        assertEquals(-1, turns.away(2, 45));
        assertEquals(-1, turns.away(3, 45));
        assertEquals(1, turns.away(4, 45));
        assertEquals(0, turns.away(1, 15));
    }

    @Test
    void nobodyWalksAroundWhenThereIsNoWay() {
        turns.unreachable(20);
        assertFalse(turns.reachable(19));
        assertTrue(turns.reachable(20));
    }

    /** Nobody finds a way up from {@code from} to {@code to}, looking every so often. */
    private void lookUp(int from, int to) {
        for (int now = from; now <= to; now += 20) turns.noWayUp(now);
    }

    @Test
    void afterThreeSecondsBelowThemTheGroupTakesCover() {
        lookUp(0, 40);
        assertFalse(turns.covers(59));
        lookUp(60, 60);
        assertTrue(turns.covers(60));
        assertTrue(turns.covers(80));
        assertFalse(turns.covers(60 + GroupTurns.LOOKS_UP_AGAIN + 1), "They have come down.");
        lookUp(200, 240);
        assertFalse(turns.covers(240), "And the count begins again.");
    }

    @Test
    void whoeverCanReachThemAnswersForAll() {
        lookUp(0, 60);
        turns.answersUp(61);
        assertFalse(turns.covers(61));
        lookUp(80, 140);
        assertTrue(turns.covers(61 + GroupTurns.ANSWERED + 1));
    }

    /** A face-off: whoever had the turn keeps out of it as the rest. */
    @Test
    void duringAFaceOffNobodyElseBegins() {
        ask(0, 3, 2, 4, 5);
        assertTrue(turns.holds(0));
        turns.reserve(1, 3);
        assertTrue(turns.barred(0, 4));
        assertFalse(turns.barred(1, 4));
        assertTrue(turns.mustWait(0, 4));
        assertFalse(turns.ask(0, 2, 0, true, 4, TWO));
        assertFalse(turns.barred(0, 3 + GroupTurns.RESERVED + 1), "Whoever stops asking for it loses it.");
        turns.reserve(1, 10);
        turns.free(2);
        assertTrue(turns.barred(0, 10));
        turns.free(1);
        assertFalse(turns.barred(0, 10));
    }

    @Test
    void theOnesAroundStepBackForAWhile() {
        ask(0, 3, 2, 4, 5);
        turns.stepBack(0, 23);
        assertTrue(turns.barred(0, 22));
        assertTrue(turns.stepsBack(0, 22));
        assertTrue(turns.mustWait(0, 5));
        assertFalse(turns.barred(1, 22));
        assertFalse(turns.barred(0, 23));
    }

    @Test
    void itIsQuietWhenNoBlowOfOthersIsUnderWay() {
        assertTrue(turns.quiet(1, 0));
        turns.started(0, 14, 25);
        assertFalse(turns.quiet(1, 20));
        assertTrue(turns.quiet(0, 20));
        assertTrue(turns.quiet(1, 26));
        turns.started(0, 60, 60);
        turns.cut(0, 50);
        assertTrue(turns.quiet(1, 50));
    }
}
