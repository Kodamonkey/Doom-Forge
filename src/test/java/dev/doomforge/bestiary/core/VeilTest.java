package dev.doomforge.bestiary.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VeilTest {
    @Test
    void inTheFogOnlyItsEyesAreSeen() {
        assertEquals(0, Veil.wanted(0.8, false, false, false));
        assertEquals(Veil.OUTSIDE, Veil.wanted(0, false, false, false));
    }

    @Test
    void itsBlowIsSeenEverywhereAndAParryMakesItSolid() {
        assertTrue(Veil.wanted(1, true, false, false) > 0.8);
        assertTrue(Veil.wanted(1, false, true, false) > 0.7);
        assertEquals(1, Veil.wanted(1, false, false, true));
    }

    @Test
    void showsBeforeHalfTheWarningIsOver() {
        float seen = 0;
        for (int t = 0; t < 6; t++) seen = Veil.step(seen, Veil.STRIKING);
        assertTrue(seen > 0.75, "" + seen);
    }

    @Test
    void stopsWhereItIsWanted() {
        assertEquals(1, Veil.step(0.95f, 1));
        assertEquals(0, Veil.step(0.02f, 0));
        assertEquals(0.4f, Veil.step(0.4f, 0.4f));
    }
}
