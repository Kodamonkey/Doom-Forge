package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DashJumpTest {
    private static final Dir NORTH = new Dir(0, -1);

    @Test void aThirdFasterInTheSameDirection() {
        Dir v = DashJump.launch(0.3, 0.4, NORTH, 0.25, 1.35);
        assertEquals(0.3 * 1.35, v.x(), 1e-9); assertEquals(0.4 * 1.35, v.z(), 1e-9);
    }
    @Test void neverSlowerThanTheEndOfTheDash() {
        assertEquals(0.25 * 1.35, DashJump.launch(0.1, 0, NORTH, 0.25, 1.35).x(), 1e-9);
    }
    @Test void withNoKeysItGoesOnWhereTheDashWent() {
        Dir v = DashJump.launch(0, 0, NORTH, 0.25, 1.35);
        assertEquals(0, v.x(), 1e-9); assertEquals(-0.3375, v.z(), 1e-9);
    }
}
