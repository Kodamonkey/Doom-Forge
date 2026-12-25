package dev.doomforge.grave.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MapPinTest {
    @Test
    void insideItIsToScale() {
        MapPin p = MapPin.of(32, -16, 64, 40, 4);
        assertEquals(new MapPin(20, -10, false), p);
    }

    @Test
    void outsideItSticksToTheEdgeInItsDirection() {
        MapPin p = MapPin.of(0, 500, 64, 40, 4);
        assertEquals(0, p.x(), 1e-9);
        assertEquals(36, p.y(), 1e-9);
        assertTrue(p.outside());
        assertEquals(Math.PI / 2, p.angle(), 1e-9);
    }

    @Test
    void atTheVeryEdgeItIsPulledInButHasNoArrow() {
        MapPin p = MapPin.of(63, 0, 64, 40, 4);
        assertEquals(36, p.x(), 1e-9);
        assertFalse(p.outside());
    }

    @Test
    void onTopOfThePlayer() {
        assertEquals(new MapPin(0, 0, false), MapPin.of(0, 0, 64, 40, 4));
    }
}
