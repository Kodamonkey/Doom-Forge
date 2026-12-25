package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GlideTest {
    private static final MovesTuning T = MovesTuning.defaults();

    /** Minecraft's vertical step after the move. */
    private static double gravity(double vy) {
        return (vy - 0.08) * 0.98;
    }

    @Test void settlesAtExactlyItsFall() {
        double vy = -0.13;
        for (int i = 0; i < 40; i++) {
            double moved = Glide.sink(vy, T.glideFall());
            if (i > 2) assertEquals(-0.12, moved, 1e-9);
            vy = gravity(moved);
        }
    }
    @Test void catchesALongFallInAFewBlocks() {
        double vy = -3;
        double fallen = 0;
        int ticks = 0;
        while (Glide.sink(vy, T.glideFall()) < -0.1201) {
            double moved = Glide.sink(vy, T.glideFall());
            fallen -= moved;
            vy = gravity(moved);
            ticks++;
        }
        assertTrue(ticks > 2 && ticks < 12, ticks + " ticks");
        assertTrue(fallen < 8, fallen + " blocks");
    }
    @Test void neverLifts() {
        for (double vy = -4; vy < 1; vy += 0.01) {
            double after = Glide.sink(vy, T.glideFall());
            assertTrue(after <= Math.max(vy, -T.glideFall()) + 1e-12);
            assertTrue(after >= vy);
        }
    }
    @Test void onlyOpensOnTheWayDown() {
        assertFalse(Glide.falling(0.3, T)); assertFalse(Glide.falling(-0.1, T)); assertTrue(Glide.falling(-0.2, T));
    }
    @Test void settlesAtItsSpeedWithAndWithoutInput() {
        for (double accel : new double[] {0, 0.0196, 0.0255}) {
            double vx = 0.1, vz = 0;
            double moved = 0;
            for (int i = 0; i < 60; i++) {
                Dir v = Glide.steer(vx, vz, new Dir(0, 1), T.glideSpeed(), accel);
                moved = v.z() + accel;
                vx = v.x() * 0.91; vz = moved * 0.91;
            }
            assertEquals(0.42, moved, 0.002, "accel " + accel);
        }
    }
    @Test void turnsAroundInUnderHalfASecond() {
        double vz = 0.38;
        int ticks = 0;
        while (vz > -0.25) {
            vz = Glide.steer(0, vz, new Dir(0, -1), T.glideSpeed(), 0).z() * 0.91;
            assertTrue(++ticks < 10);
        }
    }
    @Test void neverAddsToTheSpeedOfADash() {
        Dir v = Glide.steer(0, 0.8, new Dir(1, 0), T.glideSpeed(), 0);
        assertTrue(Math.hypot(v.x(), v.z()) <= 0.8 + 1e-9);
    }
}
