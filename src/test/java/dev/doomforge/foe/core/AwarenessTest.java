package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.Awareness.News;
import dev.doomforge.foe.core.Awareness.State;
import org.junit.jupiter.api.Test;

class AwarenessTest {
    private final Awareness foe = new Awareness(false, 0);
    private long now;

    /** Lets time pass. The last thing that happened. */
    private News pass(Awareness foe, int ticks) {
        News last = News.NONE;
        for (int i = 0; i < ticks; i++) {
            News news = foe.tick(++now);
            last = news == News.NONE ? last : news;
        }
        return last;
    }

    private News pass(int ticks) { return pass(foe, ticks); }

    private void startle() {
        foe.suspect(Awareness.FULL, now);
        assertEquals(News.STARTLED, pass(1));
    }

    private void fight() {
        foe.reveal(now);
        assertEquals(State.FIGHT, foe.state());
    }

    @Test void howLongItTakes() {
        assertEquals(6, Awareness.ticksToSee(1));
        assertEquals(6, Awareness.ticksToSee(4));
        assertEquals(30, Awareness.ticksToSee(16));
        assertEquals(46, Awareness.ticksToSee(24));
    }

    @Test void calmDoubtAndGoingToLook() {
        foe.suspect(29, now);
        assertEquals(State.CALM, foe.state());
        foe.suspect(30, now);
        assertEquals(State.DOUBT, foe.state());
        assertFalse(foe.goesToLook());
        foe.suspect(60, now);
        assertTrue(foe.goesToLook());
    }

    @Test void whoGoesToLookGoesOnUntilItIsCalm() {
        foe.suspect(60, now);
        assertTrue(foe.goesToLook());
        pass(40);
        assertEquals(State.DOUBT, foe.state());
        assertTrue(foe.goesToLook(), "although it is less sure by now: " + foe.value());
        pass(80);
        assertEquals(State.CALM, foe.state());
        assertFalse(foe.goesToLook());
    }

    @Test void itForgetsLittleByLittle() {
        foe.suspect(50, now);
        pass(20);
        assertEquals(50, foe.value(), 1e-9);
        pass(10);
        assertEquals(42, foe.value(), 1e-9);
        pass(200);
        assertEquals(0, foe.value());
        assertTrue(foe.empty());
    }

    @Test void aSuspicionNeverCalmsAnybody() {
        foe.suspect(90, now);
        foe.suspect(60, now);
        assertEquals(90, foe.value());
    }

    @Test void breathesInAndShouts() {
        startle();
        assertEquals(State.STARTLED, foe.state());
        assertEquals(News.NONE, pass(13));
        assertEquals(State.STARTLED, foe.state());
        assertEquals(News.SHOUTS, pass(1));
        assertEquals(State.FIGHT, foe.state());
    }

    @Test void aHardOneTakesLess() {
        Awareness hard = new Awareness(true, 0);
        hard.suspect(100, now);
        assertEquals(News.STARTLED, pass(hard, 1));
        assertEquals(News.NONE, pass(hard, 7));
        assertEquals(News.SHOUTS, pass(hard, 1));
    }

    @Test void noiseMakesItLookButNeverFindsAnybodyOut() {
        for (int i = 0; i < 20; i++) foe.hears(55, now);
        assertEquals(90, foe.value());
        assertEquals(News.NONE, pass(1));
        assertEquals(State.DOUBT, foe.state());
    }

    @Test void noiseTakesNothingFromWhoIsSurer() {
        foe.suspect(95, now);
        foe.hears(12, now);
        assertEquals(95, foe.value());
    }

    @Test void runningIntoItFourTimesIsBeingSeen() {
        for (int i = 0; i < 4; i++) foe.bumped(now);
        assertEquals(News.STARTLED, pass(1));
    }

    @Test void itFightsWhileItSeesOrHears() {
        fight();
        for (int i = 0; i < 5; i++) {
            pass(90);
            foe.sees(4, 4, now);
            pass(90);
            foe.hears(1, now);
        }
        assertEquals(State.FIGHT, foe.state());
        assertEquals(News.LOST, pass(100));
        assertEquals(State.SEARCH, foe.state());
    }

    @Test void itSearchesAndGivesUp() {
        fight();
        pass(100);
        assertTrue(foe.goesToLook());
        assertEquals(News.NONE, pass(199));
        assertEquals(State.SEARCH, foe.state());
        assertEquals(News.GIVES_UP, pass(1));
        assertEquals(State.CALM, foe.state());
        assertTrue(foe.empty());
    }

    @Test void whileItSearchesItFindsSooner() {
        fight();
        pass(100);
        assertEquals(60, foe.value());
        foe.sees(16, 4, now); // Each is a third of what is missing.
        assertEquals(News.NONE, pass(1));
        foe.sees(16, 4, now);
        foe.sees(16, 4, now);
        assertEquals(News.STARTLED, pass(1));
        assertEquals(News.SHOUTS, pass(14));
    }

    @Test void nothingTurnsBackWhoIsFighting() {
        fight();
        foe.suspect(60, now);
        foe.bumped(now);
        assertEquals(News.NONE, pass(1));
        assertEquals(State.FIGHT, foe.state());
    }

    @Test void beingFoundOutCutsTheBreath() {
        startle();
        pass(3);
        foe.reveal(now);
        assertEquals(State.FIGHT, foe.state());
        assertEquals(News.NONE, pass(20), "and nobody shouts later");
    }

    @Test void lettingGo() {
        fight();
        foe.letGo(now);
        assertEquals(State.CALM, foe.state());
        assertTrue(foe.empty());
    }

    @Test void whatTravels() {
        assertEquals(0, foe.step());
        foe.suspect(30, now);
        assertEquals(1, foe.step());
        foe.suspect(60, now);
        assertEquals(3, foe.step());
        foe.suspect(99, now);
        assertEquals(5, foe.step());
        startle();
        assertEquals(Awareness.STEP_STARTLED, foe.step());
        foe.reveal(now);
        assertEquals(Awareness.STEP_FIGHT, foe.step());
        pass(100);
        assertEquals(3, foe.step());
    }

    @Test void ashInItsEyesLeavesItAtSixty() {
        foe.suspect(35, now);
        foe.blinded(now);
        assertEquals(60, foe.value());
        assertTrue(foe.goesToLook());
        foe.suspect(95, now);
        foe.blinded(now);
        assertEquals(60, foe.value());
        assertEquals(State.DOUBT, foe.state());
    }

    @Test void ashInItsEyesTakesTheShoutFromIt() {
        startle();
        pass(10);
        foe.blinded(now);
        assertEquals(State.DOUBT, foe.state());
        assertEquals(News.NONE, pass(60));
    }

    /** A friend of whoever blew, whom it had hardly noticed, is no more suspicious for it. */
    @Test void ashTellsItNothingOfTheOthers() {
        foe.suspect(10, now);
        foe.forgets(now);
        assertEquals(10, foe.value());
        assertEquals(State.CALM, foe.state());
        foe.suspect(80, now);
        foe.forgets(now);
        assertEquals(60, foe.value());
        startle();
        pass(10);
        foe.forgets(now);
        assertEquals(State.DOUBT, foe.state());
        assertEquals(60, foe.value());
        assertEquals(News.NONE, pass(60));
    }

    @Test void whoFightsBlindFightsOnUntilItLosesThem() {
        fight();
        foe.blinded(now);
        assertEquals(State.FIGHT, foe.state());
        foe.loses(now);
        assertEquals(State.SEARCH, foe.state());
        assertEquals(News.GIVES_UP, pass(Awareness.SEARCHES));
    }

    @Test void onlyWhoFightsCanLoseThem() {
        foe.suspect(40, now);
        foe.loses(now);
        assertEquals(State.DOUBT, foe.state());
        assertEquals(40, foe.value());
    }

    /** A click made before the shout is still good for a moment: its player had not heard it yet. */
    @Test void whoeverHasJustShoutedIsForgivenForAMoment() {
        startle();
        assertFalse(foe.hasSeen(now, 0));
        pass(14);
        assertEquals(State.FIGHT, foe.state());
        assertTrue(foe.hasSeen(now, 0));
        assertFalse(foe.hasSeen(now, 4));
        pass(3);
        assertFalse(foe.hasSeen(now, 4));
        pass(1);
        assertTrue(foe.hasSeen(now, 4));
    }

    @Test void whoeverWasStruckKnowsAtOnce() {
        foe.reveal(now);
        assertTrue(foe.hasSeen(now, 4));
    }
}
