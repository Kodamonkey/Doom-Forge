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
