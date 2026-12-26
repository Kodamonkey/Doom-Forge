package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class JumpGraceTest {
    @Test void aJumpStillComesOutUpToThreeTicksAfterTheEdge() {
        assertTrue(JumpGrace.offTheEdge(1, -0.08, false));
        assertTrue(JumpGrace.offTheEdge(3, -0.3, false));
        assertFalse(JumpGrace.offTheEdge(4, -0.3, false));
    }
    @Test void notForWhoJumpedOrWasThrownUp() {
        assertFalse(JumpGrace.offTheEdge(2, -0.1, true));
        assertFalse(JumpGrace.offTheEdge(2, 0.2, false));
    }
    @Test void onTheGroundItIsNotNeeded() {
        assertFalse(JumpGrace.offTheEdge(0, 0, false));
    }
    @Test void theGroundIsNearIfTwoTicksOfFallReachIt() {
        // Minecraft: moves by the speed, then (v - 0.08) * 0.98.
        assertEquals(0.5 + 0.5684, JumpGrace.fallAhead(-0.5), 1e-9);
        assertEquals(0, JumpGrace.fallAhead(0.4));
    }
}
