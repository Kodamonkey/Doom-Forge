package dev.doomforge.murk.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HazeTest {
    @Test void takesTwoSeconds() {
        float shown = 0;
        int ticks = 0;
        while (shown < 1) {
            shown = Haze.approach(shown, 1);
            ticks++;
        }
        assertEquals(40, ticks, 1);
        assertEquals(0.3F, Haze.approach(0.31F, 0.3F));
    }

    @Test void goesFromTheGamesOwnToOurs() {
        assertEquals(192, Haze.distance(192, Haze.BLIND, 0));
        assertEquals(Haze.BLIND, Haze.distance(192, Haze.BLIND, 1), 1e-3);
        float half = Haze.distance(192, Haze.BLIND, 0.5F);
        assertTrue(half > Haze.BLIND && half < 192);
    }

    @Test void neverShowsMoreThanBefore() {
        assertEquals(5, Haze.distance(5, Haze.BLIND, 1), "blindness stays blind");
    }
}
