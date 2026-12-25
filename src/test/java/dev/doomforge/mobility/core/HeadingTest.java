package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HeadingTest {
    @Test void followsTheKeysWhateverTheView() {
        for (float yaw : new float[] {0, 73, 180, -120}) {
            assertEquals(Heading.FORWARD, Heading.of(yaw, DashMath.direction(yaw, 1, 0)));
            assertEquals(Heading.BACK, Heading.of(yaw, DashMath.direction(yaw, -1, 0)));
            assertEquals(Heading.LEFT, Heading.of(yaw, DashMath.direction(yaw, 0, 1)));
            assertEquals(Heading.RIGHT, Heading.of(yaw, DashMath.direction(yaw, 0, -1)));
        }
    }
    @Test void diagonalsGoForwardOrBack() {
        assertEquals(Heading.FORWARD, Heading.of(30, DashMath.direction(30, 1, 1)));
        assertEquals(Heading.FORWARD, Heading.of(30, DashMath.direction(30, 1, -1)));
        assertEquals(Heading.BACK, Heading.of(30, DashMath.direction(30, -1, 1)));
    }
}
