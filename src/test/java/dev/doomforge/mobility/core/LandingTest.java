package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class LandingTest {
    /** What Minecraft counts of a fall from this height: every tick but the one that touches the ground. */
    static float counted(double height) {
        double fallen = 0;
        double speed = 0;
        while (true) {
            speed = (speed + 0.08) * 0.98;
            if (fallen + speed >= height) return (float) fallen;
            fallen += speed;
        }
    }
    @Test void hardFromThreeBlocks() {
        assertTrue(Landing.isHard(counted(3), 1));
        assertTrue(Landing.isHard(counted(12), 1));
        assertFalse(Landing.isHard(counted(2.5), 1));
        assertFalse(Landing.isHard(counted(1.25), 1));
    }
    @Test void slimeIsSoft() { assertFalse(Landing.isHard(10, 0)); }
}
