package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PostureTest {
    private final Posture posture = new Posture(PostureTuning.defaults());

    @Test
    void comesBackAfterAWhileWithoutLosingAny() {
        posture.lose(35, 0);
        for (int t = 1; t <= 40; t++) posture.tick(t);
        assertEquals(0.65f, posture.share(), 1e-4);
        for (int t = 41; t <= 60; t++) posture.tick(t);
        assertEquals(0.80f, posture.share(), 1e-4);
    }

    @Test
    void breaksAtNothingAndStandsUpWhole() {
        assertFalse(posture.lose(99, 0));
        assertTrue(posture.lose(5, 1));
        assertTrue(posture.broken(60));
        assertFalse(posture.lose(50, 30), "It cannot break twice.");
        posture.tick(60);
        assertEquals(0, posture.share());
        assertFalse(posture.broken(61));
        posture.tick(61);
        assertEquals(1, posture.share());
    }

    @Test
    void otherNumbersKeepTheShare() {
        posture.lose(50, 0);
        posture.retune(PostureTuning.defaults().withMax(200));
        assertEquals(0.5f, posture.share(), 1e-4);
    }
}
