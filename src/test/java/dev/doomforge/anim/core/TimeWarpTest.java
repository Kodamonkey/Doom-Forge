package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class TimeWarpTest {
    @Test void contactLandsOnTargetImpact() {
        assertEquals(4f, TimeWarp.map(3, 4, 10, 3, 8), 1e-5);
        assertEquals(10f, TimeWarp.map(8, 4, 10, 3, 8), 1e-5);
        assertEquals(2f, TimeWarp.map(1.5f, 4, 10, 3, 8), 1e-5);
        assertEquals(7f, TimeWarp.map(5.5f, 4, 10, 3, 8), 1e-5);
    }
    @Test void noContactStretchesLinearly() { assertEquals(5f, TimeWarp.map(4, -1, 10, 3, 8), 1e-5); }
    @Test void zeroTargetContactStartsAtContact() { assertEquals(4f, TimeWarp.map(0, 4, 10, 0, 8), 1e-5); }
    @Test void clampsOutside() { assertEquals(10f, TimeWarp.map(20, 4, 10, 3, 8), 1e-5); assertEquals(0f, TimeWarp.map(-1, 4, 10, 3, 8), 1e-5); }
}
