package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PlungeTuningTest {
    private static final PlungeTuning T = PlungeTuning.defaults();

    @Test void hitsHarderFromHigherUpToItsCap() {
        assertEquals(1.5f, T.share(0), 1e-6);
        assertEquals(1.66f, T.share(2), 1e-5);
        assertEquals(2.3f, T.share(10), 1e-5);
        assertEquals(2.5f, T.share(12.5), 1e-5);
        assertEquals(2.5f, T.share(200), 1e-6);
    }
    @Test void neverLosesDamageForABadHeight() { assertEquals(1.5f, T.share(-3), 1e-6); }
    @Test void aCapUnderItsBaseDoesNotWeakenIt() {
        PlungeTuning low = new PlungeTuning(50f, 2, 1.6, 1.5f, 0.08f, 1f, 2.5, 0.6f, 20, 12, 5, 0.5f);
        assertEquals(1.5f, low.share(20), 1e-6);
    }
    @Test void startsOnlyOnTheWayDownLookingDownWithAirBelow() {
        assertTrue(T.starts(50, -0.1, true));
        assertFalse(T.starts(49.9f, -0.1, true));
        assertFalse(T.starts(80, 0.2, true));
        assertFalse(T.starts(80, 0, true));
        assertFalse(T.starts(80, -0.1, false));
    }
    @Test void theServerForgivesALittle() {
        assertTrue(T.allows(41, true));
        assertFalse(T.allows(39, true));
        assertFalse(T.allows(90, false));
        assertEquals(2, T.clearanceFor(false), 1e-9);
        assertEquals(1.25, T.clearanceFor(true), 1e-9);
    }
    @Test void reachesTwoAndAHalfBlocks() { assertTrue(T.reaches(2.5)); assertFalse(T.reaches(2.51)); }
}
