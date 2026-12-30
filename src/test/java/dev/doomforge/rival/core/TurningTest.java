package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.mobility.core.Swiftness;
import org.junit.jupiter.api.Test;

class TurningTest {
    /** Gorm: 6 degrees a tick, and within half of his width of a place he is there. */
    private static final double TURN = 6;
    private static final double THERE = 0.97;
    private static final double RUSH = GormTuning.defaults().body().rush() / 20;
    private static final double QUICK = RUSH * (1 + Swiftness.BONUS);
    private static final int NEVER = 600;

    /** Ticks that he needs to get to a place that far and that much to the side of where he looks. */
    private static int takes(double off, double distance, double speed, boolean slows) {
        double x = 0, z = 0, looks = 0;
        double toX = distance * Math.cos(Math.toRadians(off)), toZ = distance * Math.sin(Math.toRadians(off));
        for (int tick = 0; tick < NEVER; tick++) {
            double far = Math.hypot(toX - x, toZ - z);
            if (far < THERE) return tick;
            double away = Math.IEEEremainder(Math.toDegrees(Math.atan2(toZ - z, toX - x)) - looks, 360);
            double goes = Math.toRadians(looks + Math.clamp(away, -Turning.SIDEWAYS, Turning.SIDEWAYS));
            double step = speed * (slows ? Turning.share(away, far, speed, TURN) : 1);
            x += Math.cos(goes) * step;
            z += Math.sin(goes) * step;
            looks += Math.clamp(away, -TURN, TURN);
        }
        return NEVER;
    }

    @Test
    void atFullSpeedHeGoesRoundAPlaceBehindHim() {
        int worst = 0;
        for (double distance = 1; distance < 6; distance += 0.1) worst = Math.max(worst, takes(179, distance, QUICK, false));
        assertEquals(NEVER, worst);
    }

    @Test
    void slowingDownHeAlwaysGetsThere() {
        for (double speed : new double[] {RUSH, QUICK, 2 * QUICK}) {
            for (double distance = 1; distance < 12; distance += 0.1) {
                for (int off = -180; off <= 180; off += 3) {
                    int ticks = takes(off, distance, speed, true);
                    assertTrue(ticks <= 45 + distance / speed, off + " degrees, " + distance + " blocks at " + speed + ": " + ticks);
                }
            }
        }
    }

    @Test
    void nothingSlowsHimDownOnHisWay() {
        assertEquals(1, Turning.share(0, 0.1, QUICK, TURN));
        assertEquals(1, Turning.share(-90, 0.1, QUICK, TURN));
        assertEquals(1, Turning.share(180, 8, QUICK, TURN));
        assertEquals(1, Turning.share(180, 1, 0, TURN));
        assertTrue(Turning.share(180, 2, QUICK, TURN) < 0.5);
        assertEquals(Turning.share(150, 2, QUICK, TURN), Turning.share(-150, 2, QUICK, TURN));
    }

    /** Whoever turns at once is never slowed down, not even on top of the place. */
    @Test
    void whoeverTurnsAtOnceDoesNotSlowDown() {
        assertEquals(1, Turning.share(180, 0.01, 2 * QUICK, 180));
    }
}
