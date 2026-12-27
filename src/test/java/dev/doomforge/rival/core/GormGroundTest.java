package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GormGroundTest {
    private static boolean stoppedAt(double degrees) {
        // What is left of a step against a wall is the part that goes along it.
        return GormGround.stops(GormBlows.RUN_SPEED * Math.cos(Math.toRadians(degrees)), GormBlows.RUN_SPEED);
    }

    @Test
    void aWallHeOnlyScrapesDoesNotStopHisRun() {
        assertFalse(stoppedAt(0));
        assertFalse(stoppedAt(10));
        assertFalse(stoppedAt(25));
    }

    @Test
    void aWallInFrontOfHimDoes() {
        assertTrue(stoppedAt(45));
        assertTrue(stoppedAt(90));
    }

    @Test
    void whoeverHasNotBegunToRunIsNotStopped() {
        assertFalse(GormGround.stops(0, 0));
    }
}
