package dev.doomforge.twinblades.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BladeCutsTest {
    @Test void aBladeShinesOnlyWhileItCuts() {
        assertEquals(0f, BladeCuts.strength("wind_blade", false, 1));
        assertEquals(1f, BladeCuts.strength("wind_blade", false, 5));
        assertEquals(1f, BladeCuts.strength("wind_blade", true, 4.4f));
        assertEquals(0f, BladeCuts.strength("wind_blade", true, 9));
        assertEquals(0f, BladeCuts.strength("sword_slash_1", false, 3));
    }
    @Test void itLightsUpAndGoesOutLittleByLittle() {
        float before = 0;
        for (float t = 3.5f; t <= 5; t += 0.05f) {
            float now = BladeCuts.strength("wind_blade", false, t);
            assertTrue(now >= before && now - before < 0.25f, "at " + t);
            before = now;
        }
        assertEquals(1f, before);
    }
    @Test void theStormCutsNineTimesWithOneHandAfterTheOtherAndOnceWithBoth() {
        for (int i = 0; i < 9; i++) {
            int tick = 4 + 3 * i;
            assertEquals(1f, BladeCuts.strength("blade_storm", i % 2 == 1, tick), "cut " + i);
            assertEquals(0f, BladeCuts.strength("blade_storm", i % 2 == 0, tick), "the other hand in cut " + i);
        }
        assertEquals(1f, BladeCuts.strength("blade_storm", false, 32));
        assertEquals(1f, BladeCuts.strength("blade_storm", true, 32));
    }
}
