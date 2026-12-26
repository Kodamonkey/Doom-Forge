package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpentStreakTest {
    private static final int FULL = 3, SEQ = 7;
    private final SpentStreak spent = new SpentStreak();

    @Test void whatIsShownIsWhatThereIs() {
        assertFalse(spent.full(2, FULL, 0));
        assertTrue(spent.full(3, FULL, 1));
    }
    @Test void onceSpentItIsNotFullUntilTheServerHasTakenItAndItFillsAgain() {
        assertTrue(spent.full(3, FULL, 0));
        spent.spend(0, SEQ);
        assertFalse(spent.full(3, FULL, 0));
        assertFalse(spent.full(3, FULL, 12), "the news is still on its way");
        assertFalse(spent.full(0, FULL, 13));
        assertTrue(spent.full(3, FULL, 14), "a parry fills it at once");
    }
    /** A hit of a moment before was still to be told of. */
    @Test void itMayStillFillBeforeItGoes() {
        assertFalse(spent.full(2, FULL, 0));
        spent.spend(0, SEQ);
        assertFalse(spent.full(3, FULL, 2));
        assertFalse(spent.full(0, FULL, 4));
        assertTrue(spent.full(3, FULL, 5));
    }
    @Test void withNothingToTakeThereIsNothingToWaitFor() {
        assertFalse(spent.full(0, FULL, 0));
        spent.spend(0, SEQ);
        assertTrue(spent.full(3, FULL, 5));
    }
    @Test void aRefusalGivesItBack() {
        spent.full(3, FULL, 0);
        spent.spend(0, SEQ);
        spent.refused(SEQ - 1);
        assertFalse(spent.full(3, FULL, 1));
        spent.refused(SEQ);
        assertTrue(spent.full(3, FULL, 1));
    }
    /** Taken and filled in one tick, the client may never see it go. */
    @Test void itIsNotWaitedForForever() {
        spent.full(3, FULL, 0);
        spent.spend(0, SEQ);
        assertFalse(spent.full(3, FULL, SpentStreak.LONGEST - 1));
        assertTrue(spent.full(3, FULL, SpentStreak.LONGEST));
    }
}
