package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** On the server one press may wait behind another: what the player said of each is remembered until it is a strike. */
class ToldPressesTest {
    private static final Set<ComboFlag> OK = EnumSet.noneOf(ComboFlag.class);
    private static final ComboTuning T = ComboTuning.defaults();

    private static StrikeOrder order(Move move, int place) { return new StrikeOrder(move, place, false); }

    @Test void theSecondDoesNotMakeItForgetTheFirst() {
        ToldPresses told = new ToldPresses();
        told.add(7, order(Move.DASH, 0), 100, -1, 7);
        told.add(8, order(Move.CHAIN, 1), 103, 2, 13);
        assertEquals(new ToldPresses.Correction(7, 7, Move.CHAIN, 0, 100), told.became(7, Move.CHAIN, 0, true));
        assertEquals(new ToldPresses.Correction(8, 13, Move.CHAIN, 1, 103), told.became(8, Move.CHAIN, 1, true));
    }

    @Test void eachKeepsItsOwnCountOfTheFeet() {
        ToldPresses told = new ToldPresses();
        told.add(7, order(Move.DASH, 0), 100, -1, 7);
        told.add(8, order(Move.CHAIN, 1), 103, 2, 13);
        assertEquals(-1, told.offset(7));
        assertEquals(2, told.offset(8));
        assertEquals(0, told.offset(9), "nobody said anything of that one");
    }

    @Test void theRowIsTheLastOneThatHeldForThatPress() {
        ToldPresses told = new ToldPresses();
        told.add(7, order(Move.DASH, 0), 100, 0, 7);
        told.add(8, order(Move.CHAIN, 1), 103, 0, 13);
        told.row(7, 11);
        told.row(9, 1);
        assertEquals(11, told.became(7, Move.ROLL, 0, true).row());
        assertEquals(13, told.became(8, Move.CHAIN, 0, true).row());
    }

    @Test void whatThePlayerAlreadySeesNeedsNoAnswerUnlessItHadToWait() {
        ToldPresses told = new ToldPresses();
        told.add(7, order(Move.CHAIN, 0), 100, 0, 13);
        assertNull(told.became(7, Move.CHAIN, 0, false));
        told.add(8, order(Move.CHAIN, 0), 101, 0, 13);
        assertNotNull(told.became(8, Move.CHAIN, 0, true));
        told.add(9, order(Move.CHAIN, 0), 102, 0, 13);
        assertNotNull(told.became(9, Move.CHAIN, 1, false));
        assertNull(told.became(9, Move.DASH, 0, true), "a press is answered once");
    }

    /** Those that never became a strike must not pile up. */
    @Test void onlyTheLastOnesAreRemembered() {
        ToldPresses told = new ToldPresses();
        for (int seq = 1; seq <= 50; seq++) told.add(seq, order(Move.DASH, 0), seq, 1, 7);
        assertNull(told.became(1, Move.CHAIN, 0, true));
        assertEquals(1, told.offset(49));
        assertEquals(1, told.offset(50));
        assertTrue(told.size() <= 3, "remembers " + told.size());
    }

    /** The whole way of two presses that wait on a server that is late: the first comes out, then the other. */
    @Test void theOneThatWaitsIsNamedByTheCombo() {
        ComboState server = new ComboState();
        MoveTable sword = MoveTable.SWORD;
        assertEquals(PressResult.STARTED, server.press(100, 1, order(Move.CHAIN, 0), OK, sword, T, true));
        assertEquals(PressResult.BUFFERED, server.press(102, 2, order(Move.CHAIN, 1), 1, OK, sword, T, true));
        assertEquals(2, server.waitingSeq());
        assertEquals(PressResult.BUFFERED, server.press(103, 3, order(Move.CHAIN, 2), 2, OK, sword, T, true));
        assertEquals(2, server.waitingSeq(), "the other one comes after it");
        long now = 104;
        while (server.activeSeq() != 2) server.tick(now++, OK, T, true);
        assertEquals(3, server.waitingSeq());
        while (server.activeSeq() != 3) server.tick(now++, OK, T, true);
        assertEquals(ComboState.NO_PRESS, server.waitingSeq());
        assertEquals(List.of(), server.news());
    }
}
