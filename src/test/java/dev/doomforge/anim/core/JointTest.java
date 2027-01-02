package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Model space: y grows downwards, the player looks towards -z, pixels. */
class JointTest {
    static final Joint SHOULDER = new Joint(-5, 2, 0, Rot.ofDegrees(-90, 0, 0));

    @Test void aLeanCarriesTheShoulderAndTheArm() {
        // Leaning forward 90 degrees about the waist, ten pixels below the shoulder.
        Joint j = SHOULDER.carried(Rot.ofDegrees(90, 0, 0), 0, 12, 0);
        assertEquals(-5, j.x(), 1e-4);
        assertEquals(12, j.y(), 1e-4);
        assertEquals(-10, j.z(), 1e-4);
        // The arm pointed forward (-z) and now points down.
        double[] tip = j.rot().apply(0, 10, 0);
        assertArrayEquals(new double[] {0, 10, 0}, tip, 1e-4);
    }

    @Test void movedKeepsTheDirection() {
        Joint head = new Joint(0, 0, 0, Rot.ofDegrees(10, 20, 0)).moved(Rot.ofDegrees(90, 0, 0), 0, 12, 0);
        assertEquals(-12, head.z(), 1e-4);
        assertArrayEquals(Rot.ofDegrees(10, 20, 0).apply(1, 2, 3), head.rot().apply(1, 2, 3), 1e-5);
    }

    /** Up with an arm over the head, and ahead or back with one that stretches. */
    @Test void aShoulderGivesWithItsArm() {
        assertArrayEquals(new double[] {0, 0, 0}, Joint.shoulder(Rot.ofDegrees(0, 0, 0)), 1e-9);
        assertArrayEquals(new double[] {0, 0, -1}, Joint.shoulder(Rot.ofDegrees(-90, 0, 0)), 1e-6);
        assertArrayEquals(new double[] {0, -1.2, 0}, Joint.shoulder(Rot.ofDegrees(180, 0, 0)), 1e-6);
        assertArrayEquals(new double[] {0, 0, Math.sin(Math.toRadians(30))}, Joint.shoulder(Rot.ofDegrees(30, 0, 0)), 1e-6);
        for (int x = -180; x < 180; x += 10) for (int z = -180; z < 180; z += 10) {
            double[] give = Joint.shoulder(Rot.ofDegrees(x, 0, z));
            assertTrue(Math.hypot(give[1], give[2]) <= 1.5, "no more than the design lets it");
        }
    }

    @Test void shiftOnlyMoves() {
        Joint j = SHOULDER.shifted(1, 2, 3);
        assertEquals(-4, j.x()); assertEquals(4, j.y()); assertEquals(3, j.z());
        assertSame(SHOULDER.rot(), j.rot());
    }
}
