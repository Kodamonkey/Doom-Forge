package dev.doomforge.saga.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.saga.core.Act.Kind;
import java.util.List;
import org.junit.jupiter.api.Test;

class OpenActTest {
    private final OpenAct open = new OpenAct();

    @Test
    void sweepingFiveIsOneAct() {
        open.begin(Kind.CHAIN, 100, true);
        for (int who = 1; who <= 5; who++) {
            open.reaches(who, who == 3, 100);
        }
        open.reaches(2, false, 102); // Its second cut.
        assertEquals(new Act(Kind.CHAIN, 100, List.of(1, 2, 3, 4, 5), true, true), open.end());
        assertNull(open.end());
        assertFalse(open.isOpen());
    }

    @Test
    void oneThatReachesNobodyIsToldToo() {
        open.begin(Kind.DASH, 100, false);
        assertEquals(new Act(Kind.DASH, 100, List.of(), false, false), open.end());
    }

    @Test
    void itsTickIsThatOfTheFirstItReaches() {
        open.begin(Kind.BOLT, 100, false);
        open.reaches(7, true, 112);
        open.reaches(8, true, 115);
        assertEquals(112, open.end().tick());
    }

    @Test
    void nobodyIsReachedByWhatHasNotBegun() {
        open.reaches(7, true, 100);
        open.serves(100);
        open.becomes(Kind.LIFT);
        assertNull(open.end());
    }

    @Test
    void theNextOneKeepsNothingOfTheLast() {
        open.begin(Kind.CHAIN, 100, true);
        open.reaches(1, true, 100);
        open.end();
        open.begin(Kind.CHAIN, 120, false);
        assertEquals(new Act(Kind.CHAIN, 120, List.of(), false, false), open.end());
    }

    @Test
    void itMayTurnOutToBeAnother() {
        open.begin(Kind.CHAIN, 100, false);
        open.reaches(1, true, 100);
        open.becomes(Kind.LIFT);
        assertEquals(new Act(Kind.LIFT, 100, List.of(1), true, false), open.end());
    }

    /** What nobody threw: a trap, an explosion. */
    @Test
    void aDefenceMayServeAgainstNobody() {
        open.begin(Kind.AEGIS, 100, false);
        assertFalse(open.useful());
        open.serves(108);
        assertTrue(open.useful());
        assertEquals(new Act(Kind.AEGIS, 108, List.of(), true, false), open.end());
    }

    @Test
    void itWaitsForWhatMayStillComeOfIt() {
        open.begin(Kind.STEP, 100, false);
        open.waitUntil(107);
        open.waitUntil(103);
        assertFalse(open.due(107));
        assertTrue(open.due(108));
        open.end();
        assertFalse(open.due(200));
        open.begin(Kind.STEP, 200, false);
        assertTrue(open.due(201));
    }
}
