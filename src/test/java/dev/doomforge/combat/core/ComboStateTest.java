package dev.doomforge.combat.core;

import static dev.doomforge.combat.core.ComboEvent.Type.CANCELLED;
import static dev.doomforge.combat.core.ComboEvent.Type.IMPACT;
import static dev.doomforge.combat.core.PressResult.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ComboStateTest {
    static final ComboTuning T = ComboTuning.defaults();
    static final Set<ComboFlag> OK = EnumSet.noneOf(ComboFlag.class);

    /** Ticks from..to inclusive; each event as "tick TYPE hit". */
    static List<String> run(ComboState c, long from, long to, Set<ComboFlag> f, boolean server) {
        List<String> out = new ArrayList<>();
        for (long t = from; t <= to; t++)
            for (ComboEvent e : c.tick(t, f, T, server)) out.add(t + " " + e.type() + " " + e.hit());
        return out;
    }
    static List<String> run(ComboState c, long from, long to) { return run(c, from, to, OK, false); }

    @Test void singleHitTimeline() {
        ComboState c = new ComboState();
        assertEquals(STARTED, c.press(100, 1, OK, T, false));
        assertEquals(List.of("100 STARTED 0", "103 IMPACT 0", "108 ENDED 0"), run(c, 100, 130));
    }
    @Test void bufferedPressChainsOnEndTick() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        assertEquals(BUFFERED, c.press(102, 2, OK, T, false));
        assertEquals(List.of("103 IMPACT 0", "108 ENDED 0", "108 STARTED 1", "111 IMPACT 1", "116 ENDED 1"),
                run(c, 102, 130));
    }
    @Test void spamBuffersOnlyOne() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 100);
        List<PressResult> r = new ArrayList<>();
        for (int t = 101; t <= 106; t++) { r.add(c.press(t, t, OK, T, false)); run(c, t, t); }
        assertEquals(BUFFERED, r.get(0));
        assertTrue(r.subList(1, r.size()).stream().allMatch(x -> x == IGNORED));
        List<String> rest = run(c, 107, 140);
        assertEquals(1, rest.stream().filter(s -> s.endsWith("STARTED 1")).count());
        assertTrue(rest.stream().noneMatch(s -> s.endsWith("STARTED 2")));
    }
    @Test void pressDuringHitNeverShortensIt() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 104);
        c.press(105, 2, OK, T, false);
        List<String> log = run(c, 105, 109);
        assertTrue(log.contains("108 ENDED 0"));
        assertTrue(log.contains("108 STARTED 1"));
    }
    @Test void thirdHitThenBackToFirst() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        c.press(102, 2, OK, T, false); run(c, 102, 109);   // hit 1 starts at 108
        c.press(110, 3, OK, T, false);                     // buffered, hit 2 starts at 116
        assertEquals(List.of("111 IMPACT 1", "116 ENDED 1", "116 STARTED 2", "121 IMPACT 2", "128 ENDED 2"),
                run(c, 110, 130));
        c.press(131, 4, OK, T, false);
        assertEquals(0, c.hitIndex());
    }
    @Test void chainWindowResetsToFirstHit() {
        ComboState a = new ComboState();
        a.press(100, 1, OK, T, false); run(a, 100, 117);
        a.press(118, 2, OK, T, false);                     // 108 + 10: still chains
        assertEquals(1, a.hitIndex());
        ComboState b = new ComboState();
        b.press(100, 1, OK, T, false); run(b, 100, 118);
        b.press(119, 2, OK, T, false);
        assertEquals(0, b.hitIndex());
    }
    @Test void serverGetsSlackOnChainWindow() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, true); run(c, 100, 119, OK, true);
        c.press(120, 2, OK, T, true);                      // 108 + 10 + 2
        assertEquals(1, c.hitIndex());
    }
    @Test void cancelBeforeImpactSkipsImpact() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        c.cancel();
        assertEquals(List.of("102 CANCELLED 0"), run(c, 102, 130));
        c.press(131, 2, OK, T, false);
        assertEquals(0, c.hitIndex());
    }
    @Test void dashingBuffersUntilPushEnds() {
        ComboState c = new ComboState();
        Set<ComboFlag> dash = EnumSet.of(ComboFlag.DASHING);
        assertEquals(BUFFERED, c.press(100, 1, dash, T, false));
        assertEquals(List.of(), run(c, 100, 105, dash, false));
        assertEquals(List.of("106 STARTED 0"), run(c, 106, 106));
    }
    @ParameterizedTest
    @EnumSource(value = ComboFlag.class, names = {"NO_WEAPON", "BAD_STATE", "USING_ITEM", "HOLDING_SPELL", "LOCKED"})
    void blockedStatesIgnorePress(ComboFlag f) {
        ComboState c = new ComboState();
        assertEquals(IGNORED, c.press(100, 1, EnumSet.of(f), T, false));
        assertFalse(c.active());
    }
    @Test void losingWeaponCancelsBeforeImpact() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        assertEquals(List.of("102 CANCELLED 0"), run(c, 102, 110, EnumSet.of(ComboFlag.NO_WEAPON), false));
    }
    @Test void badStateCancels() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        assertEquals(List.of("102 CANCELLED 0"), run(c, 102, 110, EnumSet.of(ComboFlag.BAD_STATE), false));
    }
    @Test void aSpellBeingHeldCutsTheHitButNotItsRecovery() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        assertEquals(List.of("102 CANCELLED 0"), run(c, 102, 103, EnumSet.of(ComboFlag.HOLDING_SPELL), false));
        assertEquals(BUFFERED, c.press(104, 2, OK, T, false));
    }
    @Test void disabledIgnoresAndCancels() {
        ComboState c = new ComboState();
        assertEquals(IGNORED, c.press(100, 1, OK, T.withEnabled(false), false));
        c.press(100, 1, OK, T, false); c.tick(100, OK, T, false);
        assertEquals(CANCELLED, c.tick(101, OK, T.withEnabled(false), false).get(0).type());
    }
    @Test void cancelSeqOnlyTouchesThatPress() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        c.press(102, 2, OK, T, false);
        assertFalse(c.cancelSeq(2));           // drops the buffered press only
        assertTrue(c.active());
        assertFalse(c.cancelSeq(99));
        assertEquals(List.of("103 IMPACT 0"), run(c, 102, 107));
        assertTrue(c.cancelSeq(1));            // the active hit's own seq cancels it
        assertFalse(c.active());
        assertEquals(List.of("108 CANCELLED 0"), run(c, 108, 130));
    }
    @Test void bufferedPressDroppedWhenItCannotStart() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        c.press(102, 2, OK, T, false); run(c, 102, 107);
        assertEquals(List.of("108 ENDED 0", "108 DROPPED 0"),
                run(c, 108, 108, EnumSet.of(ComboFlag.USING_ITEM), false));
        assertEquals(List.of(), run(c, 109, 130));
    }
    @Test void zeroImpactFiresOnStartTick() {
        ComboTuning t = new ComboTuning(true, List.of(new HitSpec(0, 4, 1f, 0f)), 10, 0, 100, 0.5f, 2);
        ComboState c = new ComboState();
        c.press(100, 1, OK, t, false);
        assertEquals(List.of(ComboEvent.Type.STARTED, IMPACT), c.tick(100, OK, t, false).stream().map(ComboEvent::type).toList());
    }
    /** A press on the server that carries what the client decided about starting over. */
    static void sync(ComboState client, ComboState server, long now, int seq) {
        assertNotEquals(IGNORED, client.press(now, seq, OK, T, false));
        assertNotEquals(IGNORED, server.press(now, seq, client.startsOver(), OK, T, true));
    }
    @Test void serverSlackNeverPlaysAnotherHitThanTheClient() {
        for (int gap = 0; gap <= 14; gap++) {
            ComboState client = new ComboState(), server = new ComboState();
            sync(client, server, 100, 1);
            run(client, 100, 108 + gap); run(server, 100, 108 + gap, OK, true);
            sync(client, server, 109 + gap, 2);
            assertEquals(client.hitIndex(), server.hitIndex(), "gap " + gap);
        }
    }
    @Test void startingOverWaitsForTheServersHit() {
        ComboState server = new ComboState();
        server.press(100, 1, OK, T, true); run(server, 100, 106, OK, true);
        assertEquals(BUFFERED, server.press(107, 2, true, OK, T, true));
        assertEquals(List.of("108 ENDED 0", "108 STARTED 0"), run(server, 107, 108, OK, true));
    }
    @Test void startsOverTellsWhichHitThePressLeadsTo() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false);
        assertTrue(c.startsOver());
        run(c, 100, 101); c.press(102, 2, OK, T, false);
        assertFalse(c.startsOver());                       // buffered behind hit 0: leads to hit 1
        run(c, 102, 120); c.press(121, 3, OK, T, false);
        assertFalse(c.startsOver());                       // hit 1 ended at 116: hit 2
        c.cancel(); c.press(122, 4, EnumSet.of(ComboFlag.DASHING), T, false);
        assertTrue(c.startsOver());                        // buffered behind a dash that cut the combo
    }
    @ParameterizedTest
    @EnumSource(value = ComboFlag.class, names = {"NO_WEAPON", "BAD_STATE"})
    void losingTheWeaponDoesNotSkipTheRecovery(ComboFlag f) {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 103);
        assertEquals(List.of("104 CANCELLED 0"), run(c, 104, 104, EnumSet.of(f), false));
        assertEquals(BUFFERED, c.press(105, 2, OK, T, false));
        assertEquals(List.of("108 STARTED 0", "111 IMPACT 0"), run(c, 105, 111));
    }
    @Test void dashCutLeavesNoRecovery() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 103);
        c.cancel();
        assertEquals(STARTED, c.press(104, 2, OK, T, false));
    }
    @Test void cancelSeqKeepsALaterPress() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 101);
        c.press(102, 2, OK, T, false);
        assertTrue(c.cancelSeq(1));                        // refused by the server, which took press 2
        assertEquals(List.of("103 CANCELLED 0", "103 STARTED 0", "106 IMPACT 0"), run(c, 103, 106));
        assertEquals(2, c.activeSeq());
    }
    @Test void aHitCutBeforeItsFirstTickIsTellable() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false);
        assertFalse(ComboEvent.cancelled(c.tick(100, OK, T, false), 1));
        ComboState cut = new ComboState();
        cut.press(100, 1, OK, T, false); cut.cancel();
        assertTrue(ComboEvent.cancelled(cut.tick(101, OK, T, false), 1));
    }
    @Test void aKeptPressThatCannotStartIsReported() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, true); run(c, 100, 101);
        c.press(102, 2, OK, T, true); run(c, 102, 107);
        List<ComboEvent> events = c.tick(108, EnumSet.of(ComboFlag.LOCKED), T, true);
        assertEquals(List.of("ENDED 1", "DROPPED 2"), events.stream().map(e -> e.type() + " " + e.seq()).toList());
    }
    @Test void aKeptPressCutWithItsHitIsReported() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, true); run(c, 100, 101);
        c.press(102, 2, OK, T, true); c.cancel();
        assertEquals(List.of("CANCELLED 1", "DROPPED 2"),
                c.tick(103, OK, T, true).stream().map(e -> e.type() + " " + e.seq()).toList());
    }

    @Test void anotherKindOfWeaponCutsTheHitButNotItsRecovery() {
        ComboTuning heavy = WeaponProfile.defaults(WeaponKind.HEAVY).apply(T);
        ComboState c = new ComboState();
        c.press(100, 1, OK, heavy, false);                 // lasts until 112
        c.tick(100, OK, heavy, false);
        c.loseWeapon();
        assertEquals(List.of("102 CANCELLED 0"), run(c, 102, 102));
        assertEquals(BUFFERED, c.press(103, 2, OK, T, false));
        assertEquals(List.of("112 STARTED 0", "115 IMPACT 0", "120 ENDED 0"), run(c, 103, 125));
    }
    @Test void changingTwiceDoesNotSkipTheRecovery() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false);
        c.loseWeapon();
        c.loseWeapon();
        assertEquals(BUFFERED, c.press(102, 2, OK, T, false));
    }
    @Test void aHitKeepsTheNumbersItStartedWith() {
        ComboTuning heavy = WeaponProfile.defaults(WeaponKind.HEAVY).apply(T);
        ComboState c = new ComboState();
        c.press(100, 1, OK, heavy, false);
        assertEquals(List.of("100 STARTED 0", "105 IMPACT 0", "112 ENDED 0"), run(c, 100, 120));
    }

    static final HitSpec CRIT = CriticalTuning.defaults().hit();

    @Test void aCriticalFollowsTheHitInProgress() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 104);
        c.requestCritical(CRIT, 2);
        assertEquals(List.of("108 ENDED 0", "108 STARTED -1", "114 IMPACT -1", "124 ENDED -1"), run(c, 105, 130));
        c.press(131, 3, OK, T, false);
        assertEquals(0, c.hitIndex(), "after it the combo starts over");
    }
    @Test void aCriticalGoesBeforeAKeptClick() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 102);
        c.press(103, 2, OK, T, false); c.requestCritical(CRIT, 3);
        assertEquals(List.of("103 IMPACT 0", "108 ENDED 0", "108 DROPPED 0", "108 STARTED -1"), run(c, 103, 110));
        assertEquals(3, c.activeSeq()); assertEquals(CRIT, c.hit());
    }
    @Test void aCriticalTakenBackNeverStarts() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 104);
        c.requestCritical(CRIT, 2); c.requestCritical(null, 0);
        assertEquals(List.of("108 ENDED 0"), run(c, 105, 130));
    }
    @Test void aDashDropsAWaitingCritical() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 104);
        c.requestCritical(CRIT, 2); c.cancel();
        assertEquals(List.of("105 CANCELLED 0", "105 DROPPED -1"), run(c, 105, 130));
    }
    @Test void aCriticalWithoutAWeaponIsDropped() {
        ComboState c = new ComboState();
        c.requestCritical(CRIT, 2);
        assertEquals(List.of("100 DROPPED -1"), run(c, 100, 110, EnumSet.of(ComboFlag.NO_WEAPON), false));
    }
    @Test void aHitThatBouncesWaitsLongerAndStartsOver() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 102);
        c.press(103, 2, OK, T, false); run(c, 103, 103);
        c.interrupt(103, 6);
        assertFalse(c.active());
        assertEquals(List.of("104 DROPPED 0"), run(c, 104, 105), "the click kept before it is given up");
        assertEquals(PressResult.BUFFERED, c.press(106, 3, OK, T, false));
        assertEquals(List.of("114 STARTED 0", "117 IMPACT 0", "122 ENDED 0"), run(c, 106, 130));
    }
    @Test void aDashFreesTheRecoveryOfABounce() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 103);
        c.interrupt(103, 6); c.cancel();
        assertEquals(STARTED, c.press(105, 2, OK, T, false));
    }

    @Test void aRaisedGuardDropsTheClickThatWaited() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 103);
        c.interrupt(103, 6);
        assertEquals(BUFFERED, c.press(106, 2, OK, T, false));
        c.giveWay();
        assertEquals(List.of("107 DROPPED 0"), run(c, 107, 130));
    }
    @Test void aRaisedGuardShortensNoRecovery() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 103);
        c.interrupt(103, 6); c.press(106, 2, OK, T, false); c.giveWay();
        assertEquals(BUFFERED, c.press(110, 3, OK, T, false));
        assertEquals("114 STARTED 0", run(c, 111, 130).get(1));
    }
    // The server hears of a press a tick before it is ready for it.

    /** Hit, guard after the contact, and two clicks: the second one as soon as the first comes out on the player's side. */
    private static ComboState guardedWithTheServerLate(int late) {
        ComboState server = new ComboState();
        server.press(100, 1, OK, T, true); run(server, 100, 103, OK, true);
        server.giveWay();
        server.press(105 - late, 2, OK, T, true); run(server, 105 - late, 108 - late, OK, true);
        assertEquals(BUFFERED, server.press(108 - late, 3, OK, T, true));
        return server;
    }
    @Test void aPressAfterOneThatIsStillWaitingOnTheServerIsKept() {
        for (int late = 1; late <= 2; late++) {
            ComboState server = guardedWithTheServerLate(late);
            assertEquals(List.of("108 STARTED 0", "111 IMPACT 0", "116 ENDED 0", "116 STARTED 1", "119 IMPACT 1", "124 ENDED 1"),
                    run(server, 109 - late, 140, OK, true), late + " ticks late");
            assertEquals(3, server.activeSeq());
        }
    }
    @Test void soIsOneThatComesOnTheVeryTickOfTheOneBefore() {
        ComboState server = new ComboState();
        server.press(100, 1, OK, T, true); run(server, 100, 103, OK, true);
        server.giveWay();
        server.press(105, 2, OK, T, true); run(server, 105, 107, OK, true);
        assertEquals(BUFFERED, server.press(108, 3, OK, T, true));
        assertEquals(2, server.activeSeq(), "in their order");
        assertEquals(List.of("116 STARTED 1"), run(server, 108, 116, OK, true).stream().filter(e -> e.endsWith("STARTED 1")).toList());
        assertEquals(3, server.activeSeq());
    }
    /** The same on the player's own side: a click on the tick in which the kept one comes out is a strike more. */
    @Test void aClickOnTheTickOfTheKeptOneComesAfterIt() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 103);
        c.giveWay();
        c.press(105, 2, OK, T, false); run(c, 105, 107);
        c.press(108, 3, OK, T, false);
        assertEquals(2, c.activeSeq());
        run(c, 108, 116);
        assertEquals(3, c.activeSeq());
    }
    @Test void soIsTheThirdOfThreeClicksInARow() {
        ComboState server = new ComboState();
        server.press(100, 1, OK, T, true); run(server, 100, 101, OK, true);
        server.press(101, 2, OK, T, true); run(server, 102, 107, OK, true);
        assertEquals(BUFFERED, server.press(107, 3, OK, T, true), "the second one is out on the player's side");
        List<String> log = run(server, 108, 140, OK, true);
        assertTrue(log.contains("108 STARTED 1"), log.toString());
        assertTrue(log.contains("116 STARTED 2"), log.toString());
    }
    @Test void onlyOneWaitsBehindAnother() {
        ComboState server = guardedWithTheServerLate(1);
        assertEquals(IGNORED, server.press(107, 4, OK, T, true));
    }
    @Test void whateverDropsTheOneDropsTheOther() {
        ComboState server = guardedWithTheServerLate(1);
        server.giveWay();
        assertEquals(List.of(2, 3), server.tick(108, OK, T, true).stream().map(ComboEvent::seq).toList());
        assertFalse(server.buffered());
        assertEquals(List.of(), run(server, 109, 130, OK, true));
    }
    @Test void takingOneBackLeavesTheOther() {
        ComboState server = guardedWithTheServerLate(1);
        server.cancelSeq(2);
        run(server, 108, 108, OK, true);
        assertEquals(3, server.activeSeq());
        server = guardedWithTheServerLate(1);
        server.cancelSeq(3);
        assertEquals(1, run(server, 108, 140, OK, true).stream().filter(e -> e.contains("STARTED")).count());
    }
    /** On the player's own side there is nobody to be ahead of. */
    @Test void thePlayersOwnSideStillKeepsOnlyOne() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 103);
        c.giveWay();
        c.press(105, 2, OK, T, false);
        assertEquals(IGNORED, c.press(106, 3, OK, T, false));
    }

    /** What the player saw land, and cut short right after, lands on a server that is a little behind. */
    @Test void aHitThatLandedForThePlayerIsNotTakenAwayByWhatTheyDoNext() {
        ComboState mine = new ComboState();
        mine.press(100, 1, OK, T, false); run(mine, 100, 102);
        assertFalse(mine.lands(103), "today the guard on the tick of the contact is before it");
        run(mine, 103, 103);
        assertTrue(mine.lands(104));

        ComboState server = new ComboState();
        server.press(101, 1, OK, T, true); run(server, 101, 103, OK, true);
        assertFalse(server.landed());
        assertTrue(server.landedAlready(1, 103, 2, OK));
        server.giveWay();
        assertEquals(List.of("IMPACT", "CANCELLED"), server.tick(104, OK, T, true).stream().map(e -> e.type().name()).toList());
    }
    @Test void nobodyIsBelievedAboutAnotherHitOrLongBefore() {
        ComboState server = new ComboState();
        server.press(100, 1, OK, T, true); run(server, 100, 100, OK, true);
        assertFalse(server.landedAlready(1, 100, 2, OK), "three ticks early");
        run(server, 101, 102, OK, true);
        assertFalse(server.landedAlready(7, 102, 2, OK), "another one");
        for (ComboFlag gone : List.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE))
            assertFalse(server.landedAlready(1, 102, 2, EnumSet.of(gone)), "it is known only here: " + gone);
        assertFalse(server.landed());
    }

    /** Daggers that touch and a greatsword in the hand on the same tick: the blow is dealt before, and only once. */
    @Test void aBlowIsDealtBeforeTheNextWeaponIsInTheHand() {
        ComboState server = new ComboState();
        server.press(100, 1, OK, T, true); run(server, 100, 101, OK, true);
        assertTrue(server.landedAlready(1, 101, 2, OK));
        assertEquals(List.of(IMPACT), server.news().stream().map(ComboEvent::type).toList());
        server.loseWeapon();
        assertEquals(List.of(CANCELLED), server.tick(101, OK, T, true).stream().map(ComboEvent::type).toList());
        assertTrue(server.owes(107), "and it owes its recovery");
        assertFalse(server.owes(108));
    }

    @Test void aRaisedGuardBetweenHitsLeavesTheComboAlone() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 109);
        c.giveWay();
        c.press(110, 2, OK, T, false);
        assertEquals(1, c.hitIndex());
    }

    /** The news that the first hit bounced finds the client in the second: it waits as long as the server does. */
    @Test void aLateBounceCountsFromTheHitThatWasStopped() {
        ComboState server = new ComboState();
        server.press(100, 1, OK, T, true); run(server, 100, 103, OK, true);
        server.interrupt(103, 6);
        assertEquals(BUFFERED, server.press(112, 5, OK, T, true));
        ComboState client = new ComboState();
        client.press(100, 1, OK, T, false); run(client, 100, 101);
        client.press(102, 2, OK, T, false); run(client, 102, 110);
        assertEquals(2, client.activeSeq());
        client.interrupt(110, 6, 1);
        assertFalse(client.active());
        assertEquals(BUFFERED, client.press(112, 5, OK, T, false));
        assertTrue(run(server, 112, 130, OK, true).contains("114 STARTED 0"));
        assertTrue(run(client, 112, 130).contains("114 STARTED 0"));
    }
    @Test void aLateBounceOfAHitThatIsOverCountsFromItsEndToo() {
        ComboState c = new ComboState();
        c.press(100, 1, OK, T, false); run(c, 100, 110);
        c.interrupt(111, 6, 1);
        assertEquals(STARTED, c.press(114, 2, OK, T, false));
    }
    /** What is not a hit of the combo, like a form, waits for what is owed too. */
    @Test void whoeverAsksIsToldOfTheDebt() {
        ComboState c = new ComboState();
        assertFalse(c.owes(100));
        c.interrupt(100, 6);
        assertTrue(c.owes(105));
        assertFalse(c.owes(106));
    }
    @Test void aBounceOfNoKnownHitCountsFromNow() {
        ComboState c = new ComboState();
        c.interrupt(100, 6, ComboState.NO_PRESS);
        assertEquals(BUFFERED, c.press(105, 1, OK, T, false));
        assertEquals("106 STARTED 0", run(c, 105, 106).getFirst());
    }
}
