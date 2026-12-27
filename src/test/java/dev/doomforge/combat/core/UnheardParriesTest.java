package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class UnheardParriesTest {
    private static final Set<ComboFlag> FREE = EnumSet.noneOf(ComboFlag.class);
    private static final ComboTuning T = ComboTuning.defaults();
    private static final int FOE = 5;

    private final ComboState combo = new ComboState();
    private final UnheardParries unheard = new UnheardParries();

    private PressResult press(long now, int seq) {
        return combo.press(now, seq, StrikeOrder.of(Move.CHAIN), FREE, MoveTable.SWORD, T, true);
    }

    private void run(long from, long to) {
        for (long t = from; t <= to; t++) combo.tick(t, FREE, T, true);
    }

    /** A slash that the guard cuts on the tick after: it owes until 8. */
    private void owes() {
        press(0, 1);
        combo.cutByGuard(1);
        assertTrue(combo.owes(7));
        assertFalse(combo.owes(8));
    }

    @Test void theHandsAreFreeWhenThePlayerHearsOfIt() {
        owes();
        assertEquals(PressResult.BUFFERED, press(2, 2));
        UnheardParries.One one = unheard.add(2, FOE, 1, 1, combo);
        run(2, 4);
        assertFalse(combo.active(), "their own side still waits with that click");
        assertEquals(new UnheardParries.One(one.number(), 2, FOE, 1, 1, 0), unheard.heard(one.number(), 5, 1, combo).orElseThrow());
        run(5, 5);
        assertTrue(combo.active());
        assertEquals(5, combo.hitStart());
    }
    @Test void onceForEachParry() {
        int number = unheard.add(2, FOE, 0, 0, combo).number();
        assertTrue(unheard.heard(number, 3, 0, combo).isPresent());
        owes();
        assertTrue(unheard.heard(number, 4, 1, combo).isEmpty());
        assertTrue(combo.owes(4));
    }
    @Test void whatNobodyParriedIsNotHeardOf() {
        owes();
        assertTrue(unheard.heard(1, 2, 1, combo).isEmpty());
        unheard.add(2, FOE, 1, 1, combo);
        assertTrue(unheard.heard(9, 2, 1, combo).isEmpty());
        assertTrue(combo.owes(2));
    }
    @Test void theyAreHeardOfInOrder() {
        int first = unheard.add(2, FOE, 0, 0, combo).number(), second = unheard.add(4, FOE + 1, 0, 0, combo).number();
        assertEquals(FOE, unheard.heard(first, 5, 0, combo).orElseThrow().by());
        assertEquals(FOE + 1, unheard.heard(second, 7, 0, combo).orElseThrow().by());
    }

    // Whoever keeps the answer for later.

    @Test void aLaterStrikeIsForgivenNothing() {
        int number = unheard.add(0, FOE, 0, 0, combo).number();
        owes();
        assertTrue(unheard.heard(number, 2, 1, combo).isPresent(), "it is still worth a counter");
        assertTrue(combo.owes(2));
    }
    /** What counts is how many have begun, and not the number that the client gave the last one. */
    @Test void norIsOneWithASmallerNumber() {
        press(0, 10);
        run(0, 20);
        int number = unheard.add(20, FOE, 10, combo.begun(), combo).number();
        press(21, -5);
        combo.cutByGuard(22);
        assertEquals(2, combo.begun());
        assertTrue(unheard.heard(number, 23, combo.begun(), combo).isPresent());
        assertTrue(combo.owes(23));
    }
    @Test void norIsABlowThrownBackMeanwhile() {
        int number = unheard.add(0, FOE, 0, 0, combo).number();
        combo.interrupt(1, 6);
        unheard.heard(number, 2, 0, combo);
        assertTrue(combo.owes(2));
    }
    @Test void whoeverNeverAnswersDoesNotFillTheMemory() {
        int first = unheard.add(0, FOE, 0, 0, combo).number();
        for (int i = 0; i < UnheardParries.MOST; i++) unheard.add(1, FOE, 0, 0, combo);
        assertTrue(unheard.heard(first, 2, 0, combo).isEmpty());
    }

    // The player's own side.

    @Test void whatTheyHaveBegunSinceOwesItsOwn() {
        owes();
        UnheardParries.frees(2, 0, 1, combo);
        assertTrue(combo.owes(2), "that slash came after the parry");
        UnheardParries.frees(2, 1, 1, combo);
        assertFalse(combo.owes(2));
    }
}
