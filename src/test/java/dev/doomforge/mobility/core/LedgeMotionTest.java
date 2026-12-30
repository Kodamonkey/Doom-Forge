package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LedgeMotionTest {
    private static final Ledge LEDGE = new Ledge(Wall.at(0, -1, 1), 1, 4);

    @Test void grabbingTakesTheBodyToItsPlaceInTwoTicks() {
        double[] at = {0.5, 2.2, 0.5};
        for (int age = 0; age < LedgeMotion.GRAB_TICKS; age++) {
            LedgeMotion.Step step = LedgeMotion.hang(LEDGE, age, at[1], at[2], 0);
            at[0] += step.x();
            at[1] += step.y();
            at[2] += step.z();
        }
        assertEquals(4 - LedgeMotion.HANG_BELOW, at[1], 1e-9);
        assertEquals(0.7 - LedgeMotion.GAP, at[2], 1e-9);
        assertEquals(0.5, at[0]);
        LedgeMotion.Step still = LedgeMotion.hang(LEDGE, 2, at[1], at[2], 0);
        assertEquals(0, Math.abs(still.x()) + Math.abs(still.y()) + Math.abs(still.z()), 1e-9);
    }
    @Test void hangingTheySidleAlongTheWall() {
        LedgeMotion.Step step = LedgeMotion.hang(LEDGE, 5, 4 - LedgeMotion.HANG_BELOW, 0.7 - LedgeMotion.GAP, 1);
        assertEquals(LedgeMotion.SIDLE, Math.abs(step.x()), 1e-9);
        assertEquals(0, step.z(), 1e-9);
        // Looking at the wall, that is to the south, the right hand is to the west.
        assertTrue(step.x() < 0);
    }
    @Test void goingUpIsFirstUpAndThenAhead() {
        double y = 4 - LedgeMotion.HANG_BELOW;
        double z = 0.7;
        for (int age = 0; age < LedgeMotion.CLIMB_TICKS; age++) {
            LedgeMotion.Step step = LedgeMotion.climb(LEDGE, age, y);
            assertTrue(step.y() <= 0 || step.z() == 0, "tick " + age);
            y = age < LedgeMotion.RISE_TICKS ? y + step.y() : Math.max(4, y + step.y()); // The floor is under it.
            z += step.z();
            if (age == LedgeMotion.RISE_TICKS - 1) assertEquals(4, y, 0.01);
        }
        assertTrue(y >= 4);
        assertEquals(0.7 + 3 * 0.28, z, 1e-9);
    }
    @Test void aBodyHeldBackGoesOnUp() {
        assertTrue(LedgeMotion.climb(LEDGE, 6, 3.5).y() > 0);
        assertEquals(0, LedgeMotion.climb(LEDGE, 6, 3.5).z());
    }
}
