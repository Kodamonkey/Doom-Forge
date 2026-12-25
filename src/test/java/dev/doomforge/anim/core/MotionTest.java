package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MotionTest {
    final Motion m = new Motion();

    Motion.Now after(int ticks, double forward, double left, double up, boolean grounded, boolean sprinting) {
        for (int i = 0; i < ticks; i++) m.tick(forward, left, up, grounded, sprinting);
        return m.at(1);
    }

    @Test void standingStillIsNothing() {
        Motion.Now n = after(5, 0, 0, 0, true, true);
        assertEquals(0f, n.speed()); assertEquals(0f, n.air()); assertEquals(0f, n.sprint());
    }
    @Test void speedHasNoLag() {
        assertEquals(0.8f, after(1, 0.2, 0, 0, true, false).speed(), 1e-5);
        assertEquals(0.4f, m.at(0.5f).speed(), 1e-5);
        assertEquals(0f, after(1, 0, 0, 0, true, false).speed());
    }
    @Test void followsTheDirection() {
        Motion.Now n = after(12, 0, 0.2, 0, true, false);
        assertEquals(1f, n.left(), 0.01); assertEquals(0f, n.forward(), 0.01); assertEquals(0f, n.backward());
        n = after(12, -0.2, 0, 0, true, false);
        assertEquals(-1f, n.forward(), 0.01); assertEquals(1f, n.backward());
    }
    @Test void aStairIsNotAJump() {
        after(5, 0.2, 0, 0, true, false);
        assertEquals(0f, after(1, 0.2, 0, -0.08, false, false).air());
        assertEquals(1f, after(6, 0.2, 0, -0.3, false, false).air());
    }
    @Test void landingAfterAFlightBendsTheKneesForAMoment() {
        after(2, 0, 0, -0.1, false, false);
        assertEquals(0f, after(1, 0, 0, 0, true, false).dip());
        assertTrue(after(9, 0, 0, -0.5, false, false).rise() < -0.9);
        assertEquals(1f, after(1, 0, 0, 0, true, false).dip());
        assertTrue(after(6, 0, 0, 0, true, false).dip() < 0.05);
    }
}
