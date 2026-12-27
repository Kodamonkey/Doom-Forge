package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LungeTest {
    private static boolean stoppedAt(double degrees) {
        // What is left of a step against a wall is the part that goes along it.
        return Lunge.stops(0.8 * Math.cos(Math.toRadians(degrees)), 0.8);
    }

    @Test
    void aWallItOnlyScrapesDoesNotEndACharge() {
        assertFalse(stoppedAt(0));
        assertFalse(stoppedAt(10));
        assertFalse(stoppedAt(25));
    }

    @Test
    void aWallInFrontOfItDoes() {
        assertTrue(stoppedAt(45));
        assertTrue(stoppedAt(90));
    }

    @Test
    void aWallOfStepsStopsOnlyWhoeverRunsAtIt() {
        assertFalse(Lunge.headOn(-0.5));
        assertFalse(Lunge.headOn(Math.sin(Math.toRadians(25))));
        assertTrue(Lunge.headOn(Math.sin(Math.toRadians(45))));
        assertTrue(Lunge.headOn(1));
    }

    @Test
    void whoeverHasNotBegunToRunIsNotStopped() { assertFalse(Lunge.stops(0, 0)); }
}
