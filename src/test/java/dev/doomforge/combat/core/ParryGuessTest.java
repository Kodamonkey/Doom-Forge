package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ParryGuessTest {
    private static final int FOE = 7;
    private final ParryGuess guess = new ParryGuess();

    @Test void nothingFromTheStart() {
        assertEquals(StrikeWindow.NEVER, guess.since(0));
        assertEquals(ParryGuess.NOBODY, guess.open(0));
    }
    @Test void aGuessIsWorthWhatTheNewsWillBe() {
        guess.guess(100, FOE, true);
        assertEquals(FOE, guess.open(101));
        assertEquals(StrikeWindow.NEVER, guess.since(101), "the critical, and not the answer");
        guess.guess(200, FOE, false);
        assertEquals(1, guess.since(201));
        assertEquals(ParryGuess.NOBODY, guess.open(201), "somebody whom a parry does not open");
    }
    @Test void theNewsCountAgain() {
        guess.guess(100, FOE, false);
        guess.heard(108, FOE, false);
        assertEquals(0, guess.since(108));
        assertEquals(12, guess.since(120));
    }
    /** From then on they are seen open, or they are not. */
    @Test void onceItIsKnownTheOpeningIsSeenAndNotGuessed() {
        guess.guess(100, FOE, true);
        guess.look(105, false);
        assertEquals(FOE, guess.open(105), "nobody can be seen open before the news");
        guess.heard(108, FOE, true);
        guess.look(109, false);
        assertEquals(FOE, guess.open(109), "it may be told a moment later");
        guess.look(110, true);
        assertEquals(ParryGuess.NOBODY, guess.open(110));
        guess.look(112, false);
        assertEquals(StrikeWindow.NEVER, guess.since(112), "once closed it does not turn into an answer");
    }
    /** A guardian that does not reel from it. */
    @Test void whoeverTurnsOutNotToBeOpenGivesAnAnswer() {
        guess.heard(108, FOE, true);
        assertEquals(FOE, guess.open(108));
        guess.look(110, false);
        assertEquals(ParryGuess.NOBODY, guess.open(110));
        assertEquals(2, guess.since(110));
    }
    @Test void oneStrikeForEachParryAlsoIfItCameBeforeTheNews() {
        guess.guess(100, FOE, true);
        guess.spend();
        assertEquals(ParryGuess.NOBODY, guess.open(101));
        guess.heard(108, FOE, false);
        assertEquals(StrikeWindow.NEVER, guess.since(108), "the news of that one");
        guess.heard(112, FOE, false);
        assertEquals(0, guess.since(112), "the news of another one");
    }
    @Test void theNewsOfSomebodyElseAreAnother() {
        guess.guess(100, FOE, false);
        guess.spend();
        guess.heard(108, 8, false);
        assertEquals(0, guess.since(108));
        assertEquals(8, guess.foe());
    }
    @Test void newsThatNeverComeAreNotWaitedFor() {
        guess.guess(100, FOE, true);
        assertEquals(FOE, guess.open(100 + ParryGuess.WAITS));
        assertEquals(ParryGuess.NOBODY, guess.open(101 + ParryGuess.WAITS));
        guess.spend();
        guess.heard(101 + ParryGuess.WAITS, FOE, false);
        assertEquals(0, guess.since(101 + ParryGuess.WAITS));
    }
    @Test void aBlowThatHurtWasNoParry() {
        guess.guess(100, FOE, false);
        guess.wrong();
        assertEquals(StrikeWindow.NEVER, guess.since(101));
        guess.heard(110, FOE, false);
        guess.wrong();
        assertEquals(1, guess.since(111), "what is known is no guess");
    }
}
