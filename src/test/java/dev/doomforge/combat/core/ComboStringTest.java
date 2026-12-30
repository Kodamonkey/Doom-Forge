package dev.doomforge.combat.core;

import static dev.doomforge.combat.core.PressResult.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The combo with the rules of the new core: beat, debt, place in the string and active ticks. */
class ComboStringTest {
    static final ComboTuning T = ComboTuning.defaults();
    static final MoveTable SWORD = MoveTable.SWORD;
    static final Set<ComboFlag> OK = EnumSet.noneOf(ComboFlag.class);

    final ComboState c = new ComboState();
    private int seq;

    static List<String> run(ComboState c, long from, long to, Set<ComboFlag> f, boolean server) {
        List<String> out = new ArrayList<>();
        for (long t = from; t <= to; t++)
            for (ComboEvent e : c.tick(t, f, T, server)) out.add(t + " " + e.type() + " " + e.move() + " " + e.hit());
        return out;
    }
    List<String> run(long from, long to) { return run(c, from, to, OK, false); }
    PressResult press(long now, Move move, Set<ComboFlag> f) {
        return c.press(now, ++seq, StrikeOrder.of(move), f, SWORD, T, false);
    }
    PressResult press(long now, Move move) { return press(now, move, OK); }
    /** Presses and plays that tick, as the client does. */
    PressResult click(long now) { PressResult r = press(now, Move.CHAIN); run(now, now); return r; }

    /** The low cut of a light weapon: two cuts between its three ticks. */
    @Test void aStrikeOfTwoCutsReachesEachOneTwice() {
        MoveTable light = MoveTableTest.table(dev.doomforge.combat.core.WeaponKind.LIGHT);
        c.press(0, 1, StrikeOrder.of(Move.SLIDE), OK, light, T, false);
        run(0, 1);
        assertEquals(List.of("2 IMPACT SLIDE 0"), run(2, 2));
        assertTrue(c.strikes(5)); assertFalse(c.strikes(5));
        assertTrue(c.connected()); assertTrue(c.cutConnected());
        assertEquals(List.of("3 ACTIVE SLIDE 0"), run(3, 3));
        assertFalse(c.strikes(5));
        assertEquals(List.of("4 ACTIVE SLIDE 0"), run(4, 4));
        assertTrue(c.connected(), "what counts once for each strike has been counted"); assertFalse(c.cutConnected());
        assertTrue(c.strikes(5)); assertFalse(c.strikes(5));
    }

    /** Whoever counts what a strike has done waits for its last cut. */
    @Test void aStrikeCutsUntilItsLastActiveTick() {
        MoveTable light = MoveTableTest.table(dev.doomforge.combat.core.WeaponKind.LIGHT);
        c.press(0, 1, StrikeOrder.of(Move.SLIDE), OK, light, T, false);
        run(0, 1);
        assertFalse(c.cutsOn(1), "it has not landed");
        run(2, 2); assertTrue(c.cutsOn(2));
        run(3, 3); assertTrue(c.cutsOn(3));
        run(4, 4); assertFalse(c.cutsOn(4));
    }

    /** Without the new core a hit cuts once. */
    @Test void aHitOfBeforeIsOverAtOnce() {
        c.press(0, 1, OK, T, false);
        int contact = T.hit(0).impactTick();
        run(0, contact);
        assertTrue(c.landed()); assertFalse(c.cutsOn(contact));
    }

    // The beat.

    /** Measure 6: the series on the beat. */
    @Test void theSeriesOnTheBeatTakes24Ticks() {
        press(0, Move.CHAIN); run(0, 5);
        press(6, Move.CHAIN);
        assertEquals(List.of("7 ENDED CHAIN 0", "7 STARTED CHAIN 1"), run(6, 7));
        assertTrue(c.timed());
        run(8, 11); press(12, Move.CHAIN);
        assertEquals(List.of("14 ENDED CHAIN 1", "14 STARTED CHAIN 2"), run(12, 14));
        run(15, 21); press(22, Move.CHAIN);
        assertEquals(List.of("24 ENDED CHAIN 2", "24 STARTED CHAIN 0"), run(22, 24));
    }
    /** Measure 6: pressing without looking gives what there is today, exactly. */
    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void mashingTheSeriesTakes28Ticks(int every) {
        List<String> log = new ArrayList<>();
        for (int t = 0; t <= 28; t++) {
            if (t % every == 0) press(t, Move.CHAIN);
            log.addAll(run(t, t));
        }
        List<String> starts = log.stream().filter(s -> s.contains("STARTED")).toList();
        assertEquals("28 STARTED CHAIN 0", starts.get(3));
        assertEquals(List.of("0", "8", "16", "28"), starts.stream().map(s -> s.split(" ")[0]).toList());
        assertFalse(c.timed());
    }
    @ParameterizedTest
    @CsvSource({"1,8,false", "3,8,false", "4,7,true", "5,7,true", "6,7,true", "7,7,true", "8,8,false"})
    void theEdgesOfTheBeat(int pressed, int starts, boolean timed) {
        press(0, Move.CHAIN); run(0, pressed - 1);
        press(pressed, Move.CHAIN);
        assertTrue(run(pressed, 8).contains(starts + " STARTED CHAIN 1"));
        assertEquals(timed, c.timed());
    }
    @Test void onlyTheFirstPressOfAHitCounts() {
        press(0, Move.CHAIN); run(0, 1);
        assertEquals(BUFFERED, click(2)); run(3, 4);
        assertEquals(IGNORED, click(5));
        assertTrue(run(6, 8).contains("8 STARTED CHAIN 1"));
    }
    @Test void aStrikeThatMissesKeepsTheBeatToo() {
        press(0, Move.DASH); run(0, 7);
        press(8, Move.CHAIN);
        assertTrue(run(8, 9).contains("9 STARTED CHAIN 1"));
    }

    // Debt.

    @Test void theGuardCutsAtOnceAndOwesWhatWasLeft() {
        click(0); c.cutByGuard(1);
        assertEquals(List.of("1 CANCELLED CHAIN 0"), run(1, 1));
        run(2, 4);
        assertEquals(BUFFERED, press(5, Move.CHAIN));
        assertEquals(List.of("8 STARTED CHAIN 0"), run(5, 8));
    }
    @Test void theGuardDropsTheKeptClickAndTheCritical() {
        click(0); click(1); c.awaitCritical(SWORD.spec(Move.CRITICAL, 0), 9, false); c.cutByGuard(2);
        assertEquals(List.of("CANCELLED 1", "DROPPED 2", "DROPPED 9"),
                c.tick(2, OK, T, false).stream().map(e -> e.type() + " " + e.seq()).toList());
        assertEquals(List.of(), run(3, 20));
    }
    @Test void theFeetOweTheLink() {
        click(0); c.cutByFeet(1); run(1, 4);
        press(5, Move.DASH);
        assertEquals(List.of("7 STARTED DASH 0"), run(5, 7));
    }
    @Test void aRollHeardOfEarlyStillLetsTheHitLand() {
        click(0); run(0, 0); c.cutByRoll(1, 2);
        assertEquals(List.of("IMPACT 1", "CANCELLED 1"),
                c.tick(1, OK, T, true).stream().map(e -> e.type() + " " + e.seq()).toList());
    }
    @Test void aRollTooEarlyForThatOnlyCutsIt() {
        click(0); run(0, 0); c.cutByRoll(1, 1);
        assertEquals(List.of("CANCELLED 1"), c.tick(1, OK, T, true).stream().map(e -> e.type() + " " + e.seq()).toList());
    }
    @Test void rollingAgainForgivesNothing() {
        press(0, Move.CRITICAL); run(0, 6);
        c.cutByFeet(7); run(7, 9); c.cutByFeet(10); run(10, 12);
        press(13, Move.ROLL);
        assertEquals(List.of("14 STARTED ROLL 0"), run(13, 14));
    }
    @Test void theFeetAfterTheGuardOweTheLinkAndNotTheEnd() {
        click(0); c.cutByGuard(1); c.cutByFeet(2); run(1, 6);
        assertEquals(STARTED, press(7, Move.DASH));
    }
    @Test void aHitThatRanItsCourseOwesNothing() {
        click(0); run(1, 9); c.cutByFeet(10);
        assertEquals(STARTED, press(14, Move.DASH));
    }
    @Test void aBounceWaitsLongerUnlessTheFeetComeFirst() {
        click(0); run(1, 3); c.interrupt(3, 6); run(4, 9);
        press(10, Move.CHAIN);
        assertEquals(List.of("14 STARTED CHAIN 0"), run(10, 14));
        ComboState free = new ComboState();
        free.press(0, 1, StrikeOrder.of(Move.CHAIN), OK, SWORD, T, false); run(free, 0, 3, OK, false);
        free.interrupt(3, 6); free.cutByFeet(4);
        assertEquals(BUFFERED, free.press(6, 2, StrikeOrder.of(Move.DASH), OK, SWORD, T, false));
        assertTrue(run(free, 6, 7, OK, false).contains("7 STARTED DASH 0"));
    }
    @Test void aLateBounceAlsoOwesItsLink() {
        click(0); run(1, 4); click(5); run(6, 8);                // the second began on 7
        c.interrupt(8, 6, 1); c.cutByFeet(9);
        assertEquals(STARTED, press(9, Move.DASH), "the link of the first was 7");
    }
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aSpellOrAParryForgiveTheDebt(boolean spell) {
        click(0);
        if (spell) c.cutBySpell(1, SWORD.spellGrace());
        else { c.cutByGuard(1); c.parried(1); }
        assertEquals(STARTED, press(1, Move.CHAIN));
    }

    /** The feet and the guard are read before the blades move: a cut on the very tick of the contact comes after it. */
    @Test void cutOnTheTickOfItsContactItStillLands() {
        click(0); run(1, 2); c.cutByFeet(3);
        assertEquals(List.of("3 IMPACT CHAIN 0", "3 CANCELLED CHAIN 0"), run(3, 3));
        run(4, 6); press(7, Move.CHAIN);
        assertEquals(1, c.hitIndex());
    }

    /** Otherwise whoever reads the contact would find the numbers of the next hit. */
    @Test void nothingStartsOnTheTickOfAContactThatWasCut() {
        click(0); run(1, 2); c.cutBySpell(3, 0);
        assertEquals(BUFFERED, press(3, Move.DASH));
        assertEquals(List.of("3 IMPACT CHAIN 0", "3 CANCELLED CHAIN 0"), run(3, 3));
        assertEquals(List.of("4 STARTED DASH 1"), run(4, 4));
    }

    // Place in the string.

    @ParameterizedTest
    @CsvSource({"2,0", "4,1"})
    void cutBeforeItsContactItIsRepeatedAndAfterItComesTheNext(int cutAt, int next) {
        click(0); run(1, cutAt - 1); c.cutByFeet(cutAt); run(cutAt, 7);
        press(8, Move.CHAIN);
        assertEquals(next, c.hitIndex());
    }
    @ParameterizedTest
    @CsvSource({"18,1", "19,0"})
    void itIsRememberedForTenTicksAfterTheEnd(int pressed, int next) {
        click(0); run(1, pressed - 1); press(pressed, Move.CHAIN);
        assertEquals(next, c.hitIndex());
    }
    @Test void theTenTicksCountFromTheEndOfADashOrAJump() {
        click(0); run(1, 8);
        for (int t = 9; t <= 30; t++) { c.remember(t); run(t, t); }
        run(31, 39); press(40, Move.CHAIN);
        assertEquals(1, c.hitIndex());
    }
    @Test void whatIsForgottenDoesNotComeBack() {
        click(0); run(1, 20); c.remember(20);
        press(21, Move.CHAIN);
        assertEquals(0, c.hitIndex());
    }
    @ParameterizedTest
    @CsvSource({"24,1", "25,0"})
    void theSwordRemembersTwentyTicksAfterASpell(int pressed, int next) {
        click(0); run(1, 3); c.cutBySpell(4, SWORD.spellGrace()); run(4, pressed - 1);
        press(pressed, Move.CHAIN);
        assertEquals(next, c.hitIndex());
    }
    @Test void aParryKeepsThePlace() {
        click(0); run(1, 3); c.cutByGuard(4); run(4, 17); c.parried(18);
        run(18, 27); press(28, Move.CHAIN);
        assertEquals(1, c.hitIndex());
    }
    @Test void anotherWeaponStartsOver() {
        click(0); run(1, 3); c.loseWeapon(); run(4, 8);
        press(9, Move.CHAIN);
        assertEquals(0, c.hitIndex());
    }

    // Strikes that come out of a movement.

    /** Measure 7. */
    @Test void asTheThirdTheDashStrikeHitsHarder() {
        press(0, Move.CHAIN); run(0, 5); press(6, Move.CHAIN); run(6, 10);
        c.cutByFeet(11); run(11, 11);
        press(12, Move.DASH);
        assertEquals(List.of("14 STARTED DASH 2", "17 IMPACT DASH 2"), run(12, 17));
        assertEquals(1.25f, c.hit().damageFraction(), 1e-6);
        assertEquals("25 ENDED DASH 2", run(18, 25).getLast());
        press(25, Move.CHAIN);
        assertEquals(0, c.hitIndex());
    }
    @Test void anywhereElseItIsWorthWhatTheTableSays() {
        press(0, Move.ROLL);
        assertEquals(0.85f, c.hit().damageFraction()); assertEquals(Move.ROLL, c.move());
    }
    @Test void theCriticalSendsTheStringBack() {
        click(0); run(1, 8);
        press(9, Move.CRITICAL); run(9, 25);
        assertEquals(ComboState.CRITICAL, c.hitIndex());
        press(26, Move.CHAIN);
        assertEquals(0, c.hitIndex());
    }
    @Test void anAnswerTakesNoPlace() {
        click(0); run(1, 8);
        press(9, Move.ANSWER); run(9, 18);
        press(19, Move.CHAIN);
        assertEquals(1, c.hitIndex());
    }
    @Test void theSameMovementTwiceInARowIsTellable() {
        press(0, Move.ROLL); assertFalse(c.repeated()); run(0, 10);
        press(11, Move.ROLL); assertTrue(c.repeated()); run(11, 21);
        press(22, Move.DASH); assertFalse(c.repeated()); run(22, 33);
        click(34); run(35, 42); click(43);
        assertFalse(c.repeated(), "the chain never repeats itself");
    }
    @Test void aLongStrikeStaysActiveAndHitsEachOnce() {
        press(0, Move.DASH);
        assertEquals(List.of("0 STARTED DASH 0", "3 IMPACT DASH 0", "4 ACTIVE DASH 0", "5 ACTIVE DASH 0", "11 ENDED DASH 0"),
                run(0, 11));
        ComboState d = new ComboState();
        d.press(0, 1, StrikeOrder.of(Move.DASH), OK, SWORD, T, false); run(d, 0, 3, OK, false);
        assertFalse(d.connected());
        assertTrue(d.strikes(7)); assertFalse(d.strikes(7)); assertTrue(d.strikes(8)); assertTrue(d.connected());
        run(d, 4, 11, OK, false); d.press(11, 2, StrikeOrder.of(Move.CHAIN), OK, SWORD, T, false);
        assertFalse(d.connected()); assertTrue(d.strikes(7));
    }
    @Test void landedTellsTheTwoHalvesOfAHit() {
        click(0); assertFalse(c.landed()); run(1, 3); assertTrue(c.landed());
        run(4, 8); assertFalse(c.landed());
    }

    // Kept presses.

    static final Set<ComboFlag> FEET = EnumSet.of(ComboFlag.DASHING);

    @ParameterizedTest
    @CsvSource({"6,true", "7,false"})
    void outsideAHitAPressIsKeptForSixTicks(int wait, boolean starts) {
        assertEquals(BUFFERED, press(0, Move.DASH, FEET));
        run(c, 0, wait - 1, FEET, false);
        assertEquals(starts ? List.of(wait + " STARTED DASH 0") : List.of(wait + " DROPPED DASH 0"), run(wait, wait));
    }
    @Test void outsideAHitTheLastPressRules() {
        press(0, Move.DASH, FEET); run(c, 0, 4, FEET, false);
        assertEquals(BUFFERED, press(5, Move.DASH, FEET));
        assertEquals("DROPPED 1", c.tick(5, FEET, T, false).stream().map(e -> e.type() + " " + e.seq()).findFirst().orElse(""));
        run(c, 6, 10, FEET, false); run(11, 11);
        assertEquals(2, c.activeSeq());
    }
    @Test void aClickSurvivesTheDashThatCutsItsHitAndBecomesItsStrike() {
        click(0); run(1, 3); click(4);                            // on the beat, for tick 7
        c.cutByFeet(5); c.choose(Move.DASH);
        assertEquals(List.of("5 CANCELLED CHAIN 0"), run(c, 5, 8, FEET, false));
        assertEquals(List.of("9 STARTED DASH 1"), run(9, 9));
        assertFalse(c.timed());
    }
    @Test void aWeaponWithoutThatStrikeKeepsItsChain() {
        MoveTable heavy = MoveTableTest.table(WeaponKind.HEAVY);
        c.press(0, 1, StrikeOrder.of(Move.CHAIN), FEET, heavy, T, false);
        c.choose(Move.DASH); run(1, 1);
        assertEquals(Move.CHAIN, c.move());
    }
    @ParameterizedTest
    @EnumSource(value = ComboFlag.class, names = {"USING_ITEM", "HOLDING_SPELL"})
    void busyHandsKeepTheClick(ComboFlag flag) {
        assertEquals(BUFFERED, press(0, Move.CHAIN, EnumSet.of(flag)));
        assertEquals(List.of(), run(c, 0, 3, EnumSet.of(flag), false));
        assertEquals(List.of("4 STARTED CHAIN 0"), run(4, 4));
    }
    @ParameterizedTest
    @EnumSource(value = ComboFlag.class, names = {"NO_WEAPON", "BAD_STATE", "LOCKED"})
    void whoCannotFightLosesIt(ComboFlag flag) { assertEquals(IGNORED, press(0, Move.CHAIN, EnumSet.of(flag))); }
    @Test void takingASpellInHandCutsButKeepsThePlace() {
        click(0); run(1, 3);
        assertEquals(List.of("4 CANCELLED CHAIN 0"), run(c, 4, 4, EnumSet.of(ComboFlag.HOLDING_SPELL), false));
        press(5, Move.CHAIN);
        assertEquals(List.of("8 STARTED CHAIN 1"), run(5, 8));
    }

    @Test void onTheTickThatFreesAKeptPressTheLastOneCounts() {
        press(0, Move.DASH, EnumSet.of(ComboFlag.DASHING)); run(c, 0, 0, EnumSet.of(ComboFlag.DASHING), false);
        assertEquals(STARTED, press(1, Move.CHAIN));
        assertEquals(Move.CHAIN, c.order().move());
        assertFalse(c.buffered());
    }

    // The critical.

    @Test void heldOnTheBeatTheCriticalComesOnTheLink() {
        press(0, Move.CHAIN); run(0, 4); press(5, Move.CHAIN);
        c.awaitCritical(SWORD.spec(Move.CRITICAL, 0), 9, false);
        assertEquals(List.of("7 ENDED CHAIN 0", "7 DROPPED CHAIN 0", "7 STARTED CRITICAL -1", "13 IMPACT CRITICAL -1"), run(5, 13));
        press(18, Move.CHAIN);                                    // its own beat: 11 to 14
        assertTrue(run(14, 21).contains("21 STARTED CHAIN 0"));
    }
    @Test void forSomebodyOpenTheCriticalCutsAHitThatHasLanded() {
        click(0); run(1, 1); press(1, Move.CHAIN);
        c.awaitCritical(SWORD.spec(Move.CRITICAL, 0), 9, true);
        assertEquals(List.of("3 IMPACT CHAIN 0", "4 ENDED CHAIN 0", "4 DROPPED CHAIN 0", "4 STARTED CRITICAL -1"), run(2, 4));
    }
    /** The one who reads its events looks at the numbers of the strike in progress, which would be the critical's. */
    @Test void aCriticalHidesNoTickOfTheHitItCuts() {
        press(0, Move.DASH); run(0, 4);
        c.awaitCritical(SWORD.spec(Move.CRITICAL, 0), 9, true);
        assertEquals(List.of("5 ENDED DASH 0", "5 STARTED CRITICAL -1"), run(5, 5));
    }
    @Test void aCriticalWaitsForBusyHands() {
        c.awaitCritical(SWORD.spec(Move.CRITICAL, 0), 9, true);
        assertEquals(List.of(), run(c, 0, 2, EnumSet.of(ComboFlag.USING_ITEM), false));
        assertEquals(List.of("3 STARTED CRITICAL -1"), run(3, 3));
    }

    // The server.

    @Test void aBoltLeavesWithTheEdgeOnlyNearItsContact() {
        assertFalse(c.nearContact(0, 2));
        click(0);
        assertFalse(c.nearContact(0, 2));
        for (int t = 1; t <= 5; t++) { run(t, t); assertTrue(c.nearContact(t, 2), "tick " + t); }
        run(6, 6); assertFalse(c.nearContact(6, 2));
        run(7, 8); assertFalse(c.nearContact(3, 2), "it is over");
    }
    @Test void whateverFollowsABoltOfTheEdgeDoesNotTakeTheHitAway() {
        click(0); run(0, 1);
        assertTrue(c.touched(2, 2)); // The player's own blade is one tick ahead,
        c.cutBySpell(2, 0);          // and so is the spell that waited for it.
        assertEquals(List.of("IMPACT 1", "CANCELLED 1"),
                c.tick(2, OK, T, true).stream().map(e -> e.type() + " " + e.seq()).toList());
    }
    @Test void aBoltOfTheEdgeLandsTheHitOnce() {
        click(0); run(0, 1);
        assertTrue(c.touched(2, 2));
        long hits = 0;
        for (int t = 2; t <= 8; t++) hits += c.tick(t, OK, T, true).stream().filter(e -> e.type() == ComboEvent.Type.IMPACT).count();
        assertEquals(1, hits);
    }
    /** What is heard between two ticks is read in the next one, by the numbers of the strike in progress. */
    @Test void nothingStartsBeforeTheContactOfABoltOfTheEdgeIsRead() {
        click(0); run(0, 2);
        assertTrue(c.touched(2, 2));
        c.cutBySpell(2, 0);
        press(2, Move.CHAIN);
        assertEquals(List.of("3 IMPACT CHAIN 0", "3 CANCELLED CHAIN 0"), run(3, 3));
        assertEquals(List.of("4 STARTED CHAIN 1"), run(4, 4));
    }
    @Test void norDoesTheCriticalThatCameWithIt() {
        click(0); run(0, 2);
        assertTrue(c.touched(2, 2));
        c.awaitCritical(SWORD.spec(Move.CRITICAL, 0), 9, ComboState.NO_PRESS, true);
        assertEquals(List.of("3 IMPACT CHAIN 0", "3 ACTIVE CHAIN 0"), run(3, 3));
        assertEquals(List.of("4 ENDED CHAIN 0", "4 STARTED CRITICAL -1"), run(4, 4));
    }
    @Test void aBoltOfNoEdgeLandsNothing() {
        click(0); run(0, 0);
        assertFalse(c.touched(0, 2));
        c.cutBySpell(0, 0);
        assertEquals(List.of("CANCELLED 1"), c.tick(0, OK, T, true).stream().map(e -> e.type() + " " + e.seq()).toList());
    }

    /** Sends to the server what the client made of its press, {@code late} ticks after. */
    static void send(ComboState client, ComboState server, long now, int late, int seq) {
        client.press(now, seq, StrikeOrder.of(Move.CHAIN), OK, SWORD, T, false);
        StrikeOrder order = client.order();
        assertNotEquals(IGNORED, server.press(now + late, seq, order, OK, SWORD, T, true));
    }
    @Test void theServerPlaysTheSameHitOnTheSameBeat() {
        for (int late = 0; late <= 2; late++) {
            for (int pressed = 1; pressed <= 24; pressed++) {
                ComboState client = new ComboState(), server = new ComboState();
                client.press(0, 1, StrikeOrder.of(Move.CHAIN), OK, SWORD, T, false);
                server.press(0, 1, client.order(), OK, SWORD, T, true);
                run(client, 0, pressed - 1, OK, false); run(server, 0, pressed + late - 1, OK, true);
                send(client, server, pressed, late, 2);
                run(client, pressed, Math.max(8, pressed), OK, false); run(server, pressed + late, Math.max(8, pressed + late), OK, true);
                String at = "pressed " + pressed + ", late " + late;
                assertEquals(2, client.activeSeq(), at); assertEquals(2, server.activeSeq(), at);
                assertEquals(client.hitIndex(), server.hitIndex(), at);
                assertEquals(client.timed(), server.timed(), at);
            }
        }
    }
    @Test void whatTheClientForgotTheServerDoesNotRemember() {
        click(0); run(1, 18);
        press(19, Move.DASH, FEET);
        assertEquals(new StrikeOrder(Move.DASH, 0, false), c.order());
    }
    @Test void aBeatClaimedFarFromItIsNotBelieved() {
        ComboState server = new ComboState();
        server.press(0, 1, StrikeOrder.of(Move.CHAIN), OK, SWORD, T, true); run(server, 0, 0, OK, true);
        server.press(1, 2, new StrikeOrder(Move.CHAIN, 1, true), OK, SWORD, T, true);
        assertTrue(run(server, 1, 8, OK, true).contains("8 STARTED CHAIN 1"));
        assertFalse(server.timed());
    }
    @Test void aPlaceThatWasNotEarnedIsNotGiven() {
        ComboState server = new ComboState();
        server.press(0, 1, new StrikeOrder(Move.DASH, 2, false), OK, SWORD, T, true);
        assertEquals(0, server.hitIndex()); assertEquals(0.95f, server.hit().damageFraction());
    }

    // A press that the player's own side gave up.

    @ParameterizedTest
    @CsvSource({"1,5", "2,5", "3,8", "5,8"})
    void aStrikeGivenUpOwesItsRecoveryOnceItHasLanded(int at, int next) {
        click(0); run(1, at);
        c.withdraw(1);
        run(at, 4);
        press(5, Move.CHAIN);
        List<String> log = run(5, 11);
        assertTrue(log.contains(next + " STARTED CHAIN 0"), log.toString());
    }
    @Test void aKeptPressGivenUpLeavesTheStrikeAlone() {
        click(0); press(2, Move.CHAIN);
        c.withdraw(2);
        assertEquals(List.of("3 IMPACT CHAIN 0", "8 ENDED CHAIN 0"), run(2, 20).stream().filter(e -> !e.contains("ACTIVE")).toList());
    }

    // The matrix and the machine say the same about the next strike.

    @ParameterizedTest
    @CsvSource({"CHAIN,HIT_WINDUP,2,false", "CHAIN,HIT_LANDED,6,true", "CRITICAL,CRITICAL_WINDUP,5,false", "CRITICAL,CRITICAL_LANDED,12,true"})
    void theNextStrikeComesWhenTheMatrixSays(Move move, CutMatrix.Doing doing, int pressed, boolean timed) {
        press(0, move); run(0, pressed - 1); press(pressed, Move.CHAIN);
        int due = CutMatrix.of(doing, CutMatrix.Action.STRIKE).from(SWORD.spec(move, 0), timed);
        run(pressed, due - 1);
        assertEquals(1, c.activeSeq()); run(due, due); assertEquals(2, c.activeSeq());
    }

    // The air.

    /** Two strikes with their own numbers and a slam, and the combo on the ground goes on where it was. */
    @Test void theStringOfTheAirKeepsThePlaceOnTheGround() {
        press(0, Move.CHAIN); run(0, 8);
        press(9, Move.AIR); run(9, 13);
        assertEquals(6, c.spec().link());
        press(14, Move.AIR); run(14, 15);
        assertEquals(15, c.hitStart()); assertEquals(1, c.hitIndex()); assertEquals(7, c.spec().link());
        run(16, 20); press(21, Move.SLAM); run(21, 22);
        assertEquals(Move.SLAM, c.move()); assertEquals(22, c.hitStart());
        c.grounded(); run(23, 34);
        press(35, Move.CHAIN); run(35, 35);
        assertEquals(1, c.hitIndex());
    }
    @Test void theServerPutsTheCountOfTheAirRight() {
        press(0, Move.AIR); run(0, 0);
        assertTrue(c.correct(1, Move.CHAIN, 0, SWORD));
        assertFalse(c.air().struck());
        assertTrue(c.correct(1, Move.AIR, 1, SWORD));
        assertEquals(2, c.air().next());
        assertTrue(c.correct(1, Move.SLAM, 0, SWORD));
        assertTrue(c.air().struck());
        assertEquals(1, c.air().next());
    }
}
