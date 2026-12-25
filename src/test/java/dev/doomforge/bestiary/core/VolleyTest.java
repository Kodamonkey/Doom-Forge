package dev.doomforge.bestiary.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VolleyTest {
    @Test
    void threeOrbsFarEnoughApart() {
        int shots = 0;
        int last = -100;
        for (int t = -5; t < 60; t++) {
            if (Volley.shoots(t)) {
                assertTrue(t - last > 10, "Minecraft forgives the one that comes sooner");
                last = t;
                shots++;
            }
        }
        assertEquals(3, shots);
        assertTrue(Volley.shoots(0));
        assertEquals(last + 1, Volley.TICKS);
    }

    @Test
    void floatsThreeBlocksUpAndComesDownTired() {
        double open = Double.POSITIVE_INFINITY;
        assertEquals(67, Volley.floats(64, open, 2, false));
        assertEquals(64.35, Volley.floats(64, open, 2, true), 1e-9);
    }

    @Test
    void fitsUnderARoof() {
        assertEquals(64.8, Volley.floats(64, 67, 2, false), 1e-9);
        assertEquals(64.1, Volley.floats(64, 65.5, 2, false), 1e-9, "never into the ground");
    }
}
