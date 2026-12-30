package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The server made another strike of a press: the player's own side follows, without starting again. */
class ComboCorrectionTest {
    private static final MoveTable SWORD = MoveTable.SWORD;
    private static final Set<ComboFlag> OK = EnumSet.noneOf(ComboFlag.class);
    private static final ComboTuning T = ComboTuning.defaults();

    private static ComboState struck(Move move, int seq) {
        ComboState state = new ComboState();
        assertEquals(PressResult.STARTED, state.press(100, seq, new StrikeOrder(move, 0, false), OK, SWORD, T, false));
        return state;
    }

    @Test void theStrikeBecomesTheOneOfTheServerFromWhenItBegan() {
        ComboState state = struck(Move.DASH, 7);
        assertTrue(state.correct(7, Move.CHAIN, 0, SWORD));
        assertEquals(Move.CHAIN, state.move());
        assertEquals(0, state.hitIndex());
        assertEquals(100, state.hitStart());
        assertEquals(SWORD.spec(Move.CHAIN, 0).hit(), state.hit());
        List<Long> impacts = new ArrayList<>();
        for (long now = 101; now < 115; now++) {
            for (ComboEvent e : state.tick(now, OK, T, false)) {
                if (e.type() == ComboEvent.Type.IMPACT) impacts.add(now);
            }
        }
        assertEquals(List.of(100L + SWORD.spec(Move.CHAIN, 0).hit().impactTick()), impacts);
    }

    @Test void itsPlaceMayBeTheOnlyDifference() {
        ComboState state = struck(Move.CHAIN, 7);
        assertTrue(state.correct(7, Move.CHAIN, 1, SWORD));
        assertEquals(1, state.hitIndex());
        assertEquals(SWORD.spec(Move.CHAIN, 1).hit(), state.hit());
    }

    @Test void nothingElseChangesIt() {
        ComboState state = struck(Move.CHAIN, 7);
        assertFalse(state.correct(6, Move.DASH, 0, SWORD), "another press");
        assertFalse(state.correct(7, Move.CHAIN, 0, SWORD), "the same strike");
        assertFalse(state.correct(7, Move.CRITICAL, 0, SWORD), "a critical has a message of its own");
        assertFalse(state.correct(7, Move.CHAIN, 3, SWORD), "no such place");
        assertFalse(state.correct(7, Move.CHAIN, -1, SWORD), "no such place");
        assertFalse(new ComboState().correct(7, Move.DASH, 0, SWORD), "no strike");
        assertEquals(Move.CHAIN, state.move());
    }

    /** The news come late: it ends when the one of the server does, and does not hit twice. */
    @Test void oneThatHasLandedDoesNotLandAgain() {
        ComboState state = struck(Move.DASH, 7);
        long now = 101;
        for (; now <= 100 + SWORD.spec(Move.DASH, 0).hit().impactTick(); now++) state.tick(now, OK, T, false);
        assertTrue(state.correct(7, Move.CHAIN, 0, SWORD));
        assertTrue(state.landed());
        for (; state.active(); now++) {
            for (ComboEvent e : state.tick(now, OK, T, false)) assertNotEquals(ComboEvent.Type.IMPACT, e.type());
        }
        assertEquals(100 + SWORD.spec(Move.CHAIN, 0).hit().durationTicks(), now - 1);
    }

    /** A critical that came out before the news of its parry, and there was none. */
    @Test void aCriticalMayTurnOutToBeAnotherStrike() {
        ComboState state = new ComboState();
        state.press(90, 1, StrikeOrder.of(Move.CHAIN), OK, SWORD, T, false);
        for (long now = 90; now < 100; now++) state.tick(now, OK, T, false);
        state.awaitCritical(SWORD.spec(Move.CRITICAL, 0), 7, true);
        state.tick(100, OK, T, false);
        assertEquals(Move.CRITICAL, state.move());
        assertFalse(state.correct(7, Move.CRITICAL, 0, SWORD), "the same strike");
        assertTrue(state.correct(7, Move.CHAIN, 0, SWORD));
        assertEquals(Move.CHAIN, state.move());
        assertEquals(0, state.hitIndex());
        assertEquals(100, state.hitStart());
    }

    /** Of a kept press the news may come before it starts here: the two clocks do not tick at the same moment. */
    @Test void newsOfOneThatStillWaitsAreRemembered() {
        ComboState state = struck(Move.CHAIN, 7);
        assertEquals(PressResult.BUFFERED, state.press(104, 8, new StrikeOrder(Move.CHAIN, 1, false), OK, SWORD, T, false));
        state.choose(Move.DASH);
        assertFalse(state.correct(8, Move.CHAIN, 1, SWORD), "nothing to see yet");
        assertEquals(Move.CHAIN, state.move());
        assertEquals(7, state.activeSeq());
        state.choose(Move.DASH);
        for (long now = 105; state.activeSeq() == 7 && now < 130; now++) state.tick(now, OK, T, false);
        assertEquals(8, state.activeSeq());
        assertEquals(Move.CHAIN, state.move());
        assertEquals(1, state.hitIndex());
    }

    @Test void theyAreOnlyForThatPress() {
        ComboState state = struck(Move.CHAIN, 7);
        state.press(104, 8, new StrikeOrder(Move.CHAIN, 1, false), OK, SWORD, T, false);
        state.correct(8, Move.CHAIN, 1, SWORD);
        state.cancelSeq(8);
        state.press(105, 9, new StrikeOrder(Move.CHAIN, 1, false), OK, SWORD, T, false);
        state.choose(Move.DASH);
        for (long now = 106; state.activeSeq() == 7 && now < 130; now++) state.tick(now, OK, T, false);
        assertEquals(9, state.activeSeq());
        assertEquals(Move.DASH, state.move());
    }

    /** With the count of the client a tick behind, the row is still the one of the strike. */
    @Test void theRowIsTheOneOfTheClientsCount() {
        StrikeChoice.Facts facts = new StrikeChoice.Facts();
        facts.moves = EnumSet.allOf(Move.class);
        facts.sinceDash = 5;
        assertEquals(new StrikeChoice.Strike(13, Move.CHAIN), StrikeChoice.strike(facts, 0));
        assertEquals(new StrikeChoice.Strike(7, Move.DASH), StrikeChoice.strike(facts, -1));
        assertEquals(5, facts.sinceDash);
    }
}
