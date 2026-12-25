package dev.doomforge.bestiary.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CinderFuseTest {
    @Test
    void burstsFourteenTicksAfterDying() {
        assertFalse(CinderFuse.bursts(13));
        assertTrue(CinderFuse.bursts(14));
    }

    @Test
    void getsHotterAllTheTime() {
        assertEquals(0, CinderFuse.heat(0));
        assertEquals(1, CinderFuse.heat(14), 1e-6);
        for (int t = 1; t <= 14; t++) {
            assertTrue(CinderFuse.heat(t) > CinderFuse.heat(t - 1));
        }
        assertTrue(CinderFuse.heat(7) < 0.5, "most of it comes at the end");
    }

    @Test
    void reachesAPlayerWhoseMiddleIsWithinItsRadius() {
        assertTrue(CinderFuse.catches(1.8, 0.3, 0, 1.8));
        assertFalse(CinderFuse.catches(1.85, 0.3, 0, 1.8));
        assertTrue(CinderFuse.catches(2.1, 0.7, 0, 2.6), "a wider body is caught from further");
    }

    @Test
    void doesNotReachAnotherFloor() {
        assertFalse(CinderFuse.catches(0, 0.3, 2.5, 1.8));
        assertFalse(CinderFuse.catches(0, 0.3, -4, 1.8));
    }
}
