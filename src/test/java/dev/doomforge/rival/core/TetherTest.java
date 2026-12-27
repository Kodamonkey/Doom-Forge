package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TetherTest {
    private final Tether tether = new Tether();
    private double x;
    private double z;

    private double go(double dx, double dz, double foeX, double foeZ) {
        x += dx;
        z += dz;
        return tether.strays(x, z, foeX, foeZ);
    }

    @Test
    void beginsWhereTheFightBegins() {
        x = 100;
        z = -30;
        assertEquals(0, go(0, 0, 105, -30));
    }

    @Test
    void goingAfterWhoeverRunsCounts() {
        go(0, 0, 5, 0);
        double strays = 0;
        for (int i = 0; i < 100; i++) {
            strays = go(0.4, 0, x + 5.4, 0);
        }
        assertEquals(40, strays, 1.0E-6);
    }

    @Test
    void backingOffDoesNot() {
        go(0, 0, -5, 0);
        for (int i = 0; i < 500; i++) {
            assertEquals(0, go(0.2, 0.05, x - 5, z), 1.0E-6);
        }
    }

    /** Somebody who shoots at it from afar without moving has not run. */
    @Test
    void walkingUpToWhoeverStandsStillDoesNotCount() {
        go(0, 0, 35, 0);
        for (int i = 0; i < 80; i++) {
            assertEquals(0, go(0.4, 0, 35, 0), 1.0E-6);
        }
        double strays = 0;
        for (int i = 0; i < 50; i++) {
            strays = go(0.4, 0, x + 3.4, 0);
        }
        assertEquals(20, strays, 0.5, "Now they do.");
    }

    @Test
    void whoeverRunsWithoutItBehindHasNotDrawnIt() {
        go(0, 0, 5, 0);
        assertEquals(0, go(0, 0, 40, 0));
    }

    @Test
    void backingOffKeepsWhatItHadStrayed() {
        go(0, 0, 5, 0);
        assertEquals(10, go(10, 0, 15, 0), 1.0E-6);
        assertEquals(10, go(-1, 0, 15, 0) + 1, 1.0E-6);
        double was = go(0, 0, 15, 5);
        assertTrue(go(3, -9, 15, 5) <= was + 1.0E-6, "It goes away from them.");
    }

    @Test
    void backingOffTowardsItsPlaceBringsItNearer() {
        go(0, 0, 10, 0);
        go(10, 0, 20, 0);
        assertEquals(6, go(-4, 0, 20, 0), 1.0E-6);
    }

    @Test
    void comingBackUndoesIt() {
        go(0, 0, 5, 0);
        go(15, 0, 20, 0);
        assertEquals(0, go(0, 0, 4, 0), 1.0E-6);
    }

    /** Back and forth, as a duel goes: what it backs off must not come back as ground gained. */
    @Test
    void aDuelThatDriftsNeverStraysFar() {
        go(0, 0, -6, 0);
        double most = 0;
        for (int i = 0; i < 200; i++) {
            for (int j = 0; j < 10; j++) {
                most = Math.max(most, go(0.3, 0, x - 5, 0));
            }
            for (int j = 0; j < 10; j++) {
                most = Math.max(most, go(-0.1, 0, x - 8, 0));
            }
        }
        assertTrue(x > 300, "It has gone far: " + x);
        assertTrue(most < 3, "And yet it has not strayed: " + most);
    }

    @Test
    void forgetsBetweenFights() {
        go(0, 0, 5, 0);
        go(10, 0, 15, 0);
        tether.untie();
        assertEquals(0, go(5, 0, 20, 0));
        assertEquals(2, go(2, 0, 22, 0), 1.0E-6);
    }

    @Test
    void tellsWhereItIsTied() {
        go(0, 0, -5, 0);
        go(8, 0, -5, 0);
        assertEquals(8, tether.x(), 1.0E-6);
        assertEquals(0, tether.z(), 1.0E-6);
    }
}
