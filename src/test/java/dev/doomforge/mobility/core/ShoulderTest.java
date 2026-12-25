package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ShoulderTest {
    @Test void behindTheShoulderInTheOpen() {
        assertEquals(0.75, Shoulder.wanted(0.75, 2, 4, 4));
        assertEquals(-0.75, Shoulder.wanted(-0.75, 2, 4, 4));
    }
    @Test void centredWithAWallBesideOrBehindThatSide() {
        assertEquals(0, Shoulder.wanted(0.75, 0.6, 4, 4));
        assertEquals(0, Shoulder.wanted(0.75, 2, 1, 4));
        assertEquals(0.75, Shoulder.wanted(0.75, 2, 1, 1), "a wall behind both sides changes nothing");
    }
    @Test void goesThereInAFewTicks() {
        double x = 0.75;
        int ticks = 0;
        while (x != 0) { x = Shoulder.step(x, 0); ticks++; }
        assertTrue(ticks > 3 && ticks < 14, ticks + "");
    }
    @Test void neverInsideTheWall() {
        assertEquals(0.3, Shoulder.clamp(0.75, 0.5), 1e-9);
        assertEquals(-0.3, Shoulder.clamp(-0.75, 0.5), 1e-9);
        assertEquals(0, Shoulder.clamp(0.75, 0.1), 1e-9);
    }
}
