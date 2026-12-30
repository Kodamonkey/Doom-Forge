package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.UseTap.Becomes;
import org.junit.jupiter.api.Test;

class UseTapTest {
    private final UseTap tap = new UseTap();

    @Test void lettingGoBeforeFiveTicksTalks() {
        tap.begin(7);
        for (int i = 1; i < UseOrder.TAP_TICKS; i++) {
            assertEquals(Becomes.WAITS, tap.tick(true));
        }
        assertEquals(Becomes.TALK, tap.tick(false));
        assertEquals(7, tap.whom());
        assertFalse(tap.waiting());
    }

    @Test void holdingItIsTheGuard() {
        tap.begin(7);
        for (int i = 1; i < UseOrder.TAP_TICKS; i++) {
            tap.tick(true);
        }
        assertEquals(Becomes.GUARD, tap.tick(true));
        assertFalse(tap.waiting());
    }

    @Test void aClickWithinATickTalks() {
        tap.begin(7);
        assertTrue(tap.waiting());
        assertEquals(Becomes.TALK, tap.tick(false));
    }

    @Test void forgottenItIsNothing() {
        tap.begin(7);
        tap.forget();
        assertFalse(tap.waiting());
    }
}
