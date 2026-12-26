package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The server counts the ticks since a movement by itself, and may be a little early or late. */
class StrikeConfirmTest {
    private static Move confirm(Move told, int sinceDash, int sinceRoll) {
        StrikeChoice.Facts f = new StrikeChoice.Facts();
        f.moves = StrikeChoice.ARENA;
        f.sinceDash = sinceDash;
        f.sinceRoll = sinceRoll;
        return StrikeChoice.choose(f, StrikeChoice.offset(told, f, 2));
    }

    @Test void theClientIsBelievedAtTheEdgeOfAWindow() {
        assertEquals(Move.DASH, confirm(Move.DASH, 6, StrikeWindow.NEVER));
        assertEquals(Move.CHAIN, confirm(Move.CHAIN, 3, StrikeWindow.NEVER));
        assertEquals(Move.ROLL, confirm(Move.ROLL, StrikeWindow.NEVER, 5));
        assertEquals(Move.CHAIN, confirm(Move.CHAIN, StrikeWindow.NEVER, 4));
    }
    @Test void butNotFurtherAway() {
        assertEquals(Move.CHAIN, confirm(Move.DASH, 7, StrikeWindow.NEVER));
        assertEquals(Move.DASH, confirm(Move.CHAIN, 2, StrikeWindow.NEVER));
        assertEquals(Move.CHAIN, confirm(Move.ROLL, StrikeWindow.NEVER, StrikeWindow.NEVER));
        assertEquals(Move.DASH, confirm(Move.CRITICAL, 0, StrikeWindow.NEVER));
    }
    @Test void theFactsStayAsTheyWere() {
        StrikeChoice.Facts f = new StrikeChoice.Facts();
        f.sinceDash = 6;
        StrikeChoice.choose(f, StrikeChoice.offset(Move.DASH, f, 2));
        assertEquals(6, f.sinceDash);
        assertEquals(StrikeWindow.NEVER, f.sinceRoll);
    }
}
