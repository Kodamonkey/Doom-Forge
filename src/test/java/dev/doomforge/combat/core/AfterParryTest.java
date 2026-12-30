package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AfterParryTest {
    private static final int FOE = 7;
    private final AfterParry after = new AfterParry();

    @Test void withoutAParryThereIsNothing() {
        assertEquals(StrikeWindow.NEVER, after.since(0, 2));
        assertEquals(AfterParry.SHUT, after.opening(FOE));
        assertFalse(after.opened());
    }
    /** Their click may be what says that they know. */
    @Test void untilThePlayerKnowsItIsAsIfItWereNow() {
        after.parried(100, FOE, AfterParry.SHUT);
        assertEquals(0, after.since(100, 0));
        assertEquals(0, after.since(112, 0));
        assertEquals(0, after.since(100 + AfterParry.UNHEARD, 0));
        assertEquals(StrikeWindow.NEVER, after.since(101 + AfterParry.UNHEARD, 0), "whoever never says so does not keep it");
    }
    @Test void itCountsFromWhenTheyKnow() {
        after.parried(100, FOE, AfterParry.SHUT);
        after.heard(100, 106);
        assertEquals(4, after.since(110, 0));
        assertEquals(2, after.since(110, 2));
        assertEquals(0, after.since(107, 2));
        after.heard(100, 111);
        assertEquals(5, after.since(111, 0), "the same news twice");
    }
    /** A strike that waits here since before turns into the answer when it does on the player's own side. */
    @Test void whatIsOnlyKnownHereDoesNotCount() {
        after.parried(100, FOE, AfterParry.SHUT);
        assertEquals(StrikeWindow.NEVER, after.sinceKnown(103));
        after.heard(100, 106);
        assertEquals(1, after.sinceKnown(107));
        after.spend();
        assertEquals(StrikeWindow.NEVER, after.sinceKnown(107));
    }
    @Test void whomItOpenedGetsNoAnswer() {
        after.parried(100, FOE, 100);
        after.heard(100, 100);
        assertEquals(StrikeWindow.NEVER, after.since(101, 2));
        assertEquals(StrikeWindow.NEVER, after.sinceKnown(101));
    }
    @Test void theNewsOfAnOlderOneSayNothingOfThis() {
        after.parried(90, FOE, AfterParry.SHUT);
        after.parried(100, FOE, AfterParry.SHUT);
        after.heard(90, 101);
        assertEquals(0, after.since(108, 0));
    }
    /** One that nobody answered is still there: it must not pass for the parry that a new click is about. */
    @Test void anOldOneGivesNoAnswerAnyMore() {
        assertFalse(after.answers(100, 2));
        after.parried(100, FOE, AfterParry.SHUT);
        assertTrue(after.answers(110, 2), "nobody knows of it yet");
        after.heard(100, 104);
        assertTrue(after.answers(118, 2));
        assertFalse(after.answers(119, 2));
        after.parried(120, FOE, 120);
        assertFalse(after.answers(121, 2), "it opened them: it is for a critical");
    }
    @Test void oneStrikeForEachParry() {
        after.parried(100, FOE, AfterParry.SHUT);
        after.spend();
        after.heard(100, 104);
        assertEquals(StrikeWindow.NEVER, after.since(105, 2));
        after.parried(110, FOE, AfterParry.SHUT);
        assertEquals(0, after.since(110, 2));
    }
    @Test void whoeverItOpenedIsKnownByWhen() {
        after.parried(100, FOE, 100);
        assertTrue(after.opened());
        assertEquals(100, after.opening(FOE));
        assertEquals(AfterParry.SHUT, after.opening(8), "somebody else");
        after.spend();
        assertEquals(AfterParry.SHUT, after.opening(FOE));
    }
}
