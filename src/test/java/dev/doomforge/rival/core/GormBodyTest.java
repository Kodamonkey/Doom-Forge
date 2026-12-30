package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.mobility.core.Swiftness;
import dev.doomforge.rival.core.GormCrust.Way;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

/** His crust, the floor he walks on and what falls on it. */
class GormBodyTest {
    private static final GormTuning T = GormTuning.defaults();
    private static final GormGround HALL = new GormGround(15);

    @Test
    void littleGetsThroughFromTheFront() {
        assertEquals(T.shutShare(), GormCrust.share(T, false, Way.PLAIN, false));
        assertTrue(T.shutShare() < 0.25);
        for (float more : new float[] {GormCrust.share(T, true, Way.PLAIN, false), GormCrust.share(T, false, Way.PLAIN, true),
                GormCrust.share(T, false, Way.CRITICAL, false), GormCrust.share(T, false, Way.PLUNGE, false)}) {
            assertTrue(more >= 3 * T.shutShare(), "" + more);
        }
    }

    @Test
    void openIsNeverWorse() {
        for (Way way : Way.values()) {
            for (boolean behind : new boolean[] {false, true}) {
                assertTrue(GormCrust.share(T, true, way, behind) >= GormCrust.share(T, false, way, behind));
            }
        }
    }

    @Test
    void behindIsBehind() {
        assertFalse(GormCrust.behind(1, 0));
        assertFalse(GormCrust.behind(0, 1));
        assertFalse(GormCrust.behind(0, 0));
        assertTrue(GormCrust.behind(-1, 0));
        assertTrue(GormCrust.behind(-1, 1));
        assertTrue(GormCrust.behind(-1, -1));
    }

    @Test
    void theHallHoldsHim() {
        assertTrue(HALL.holds(0, 14.5, 1));
        assertFalse(HALL.holds(0, 15, 1));
        assertFalse(HALL.holds(13, 13, 1));
        SplittableRandom dice = new SplittableRandom(1);
        for (int i = 0; i < 2000; i++) {
            double x = dice.nextDouble(-30, 30), z = dice.nextDouble(-30, 30);
            double[] in = HALL.within(x, z, 1);
            assertTrue(HALL.holds(in[0], in[1], 1), x + " " + z);
            if (HALL.holds(x, z, 1)) assertEquals(0, Math.hypot(in[0] - x, in[1] - z), 1e-6);
        }
    }

    /** The cut corners are steps of whole blocks: the first ones outside are those whose two distances add up to 24. */
    @Test
    void heLeansOnACutCornerWhereverOneOfItsStepsStopsHim() {
        double half = 0.975, step = GormBlows.RUN_SPEED;
        for (int x = 9; x <= 15; x++) {
            int z = 24 - x;
            // Against the step along z, having gone on along x with the rest of his own.
            for (double inside = 0; inside <= step; inside += 0.05) {
                assertTrue(HALL.leansOnCorner(-(x - 0.5 - half - inside), z - 0.5 - half, half), x + " " + z + " " + inside);
            }
        }
        assertFalse(HALL.leansOnCorner(14.5, 2, half), "a straight wall");
        assertFalse(HALL.leansOnCorner(8, 8, half), "nowhere near");
        assertEquals(0, GormGround.intoCorner(-13, 9, 0.7, 0.7), 0.01);
        assertEquals(1, GormGround.intoCorner(-13, 9, -0.7071, 0.7071), 0.01);
    }

    /** He is two blocks wide and has to go between any two of them, and between them and the wall. */
    @Test
    void thereIsRoomAroundEveryPillar() {
        for (double[] foot : GormGround.sixPillars()) {
            for (int i = 0; i < 64; i++) {
                double x = foot[0] + Math.sin(i * Math.PI / 32) * 4.2, z = foot[1] + Math.cos(i * Math.PI / 32) * 4.2;
                assertTrue(HALL.holds(x, z, 1), "beside " + foot[0] + " " + foot[1]);
                assertTrue(GormGround.sixPillars().stream().noneMatch(p -> GormGround.touches(x - p[0], z - p[1], 1)));
            }
        }
    }

    @Test
    void theRainLeavesAWayThrough() {
        SplittableRandom dice = new SplittableRandom(2);
        for (int fight = 0; fight < 200; fight++) {
            List<double[]> marks = new ArrayList<>();
            double x = dice.nextDouble(-10, 10), z = dice.nextDouble(-10, 10);
            for (int i = 0; i < GormRain.balls(true); i++) {
                double[] at = GormRain.next(x, z, 0, 0, marks, HALL, () -> (float) dice.nextDouble());
                if (i == 0) assertNotNull(at);
                if (at == null) continue;
                for (double[] other : marks) {
                    assertTrue(Math.hypot(at[0] - other[0], at[1] - other[1]) >= 2 * GormRain.RADIUS + 1.2);
                }
                assertTrue(HALL.holds(at[0], at[1], 0));
                marks.add(at);
            }
        }
    }

    @Test
    void whoeverKeepsWalkingIsNeverUnderOne() {
        SplittableRandom dice = new SplittableRandom(3);
        for (int fight = 0; fight < 4000; fight++) {
            // As in Minecraft and as everybody walks here.
            double step = fight % 2 == 0 ? 0.2158 : 0.2158 * (1 + Swiftness.BONUS);
            double around = dice.nextDouble(4, 11), start = dice.nextDouble(2 * Math.PI);
            List<double[]> marks = new ArrayList<>();
            for (int i = 0; i < GormRain.balls(true); i++) {
                double turn = start + i * GormRain.APART * step / around, lands = turn + GormRain.FALL * step / around;
                double x = Math.sin(turn) * around, z = Math.cos(turn) * around;
                double[] at = GormRain.next(x, z, Math.cos(turn) * step, -Math.sin(turn) * step, marks, null, () -> (float) dice.nextDouble());
                if (at == null) continue;
                marks.add(at);
                double off = Math.hypot(Math.sin(lands) * around - at[0], Math.cos(lands) * around - at[1]);
                assertTrue(off > GormRain.RADIUS + 0.3, "ball " + i + ", " + off + " blocks away, walking at " + around);
            }
        }
    }

    /** From one side of the hall to the other and past him: neither the balls nor what they leave burning. */
    @Test
    void whoeverWalksPastHimIsNotBurntEither() {
        SplittableRandom dice = new SplittableRandom(4);
        int throwsAt = new GormBlows(1).rain().firstImpact(), sets = 20;
        for (int fight = 0; fight < 2000; fight++) {
            double step = fight % 2 == 0 ? 0.2158 : 0.2158 * (1 + Swiftness.BONUS);
            double aside = fight % 4 < 2 ? 1.8 : -1.8;
            List<double[]> marks = new ArrayList<>();
            List<Integer> thrown = new ArrayList<>();
            int balls = GormRain.balls(fight % 8 < 4);
            for (int tick = 0; tick < 110; tick++) {
                double z = -11 + Math.max(0, tick - sets) * step;
                assertTrue(GormGround.sixPillars().stream().noneMatch(p -> GormGround.touches(aside - p[0], z - p[1], 0.3)));
                if (tick >= throwsAt && (tick - throwsAt) % GormRain.APART == 0 && (tick - throwsAt) / GormRain.APART < balls) {
                    double[] at = GormRain.next(aside, z, 0, tick > sets ? step : 0, marks, HALL, () -> (float) dice.nextDouble());
                    if (at != null) {
                        marks.add(at);
                        thrown.add(tick);
                    }
                }
                for (int i = 0; i < marks.size(); i++) {
                    double off = Math.hypot(aside - marks.get(i)[0], z - marks.get(i)[1]);
                    assertTrue(tick < thrown.get(i) + GormRain.FALL || off > GormRain.RADIUS, "ball " + i + " at " + tick + ": " + off);
                }
            }
        }
    }

    @Test
    void theFirstBallFallsWhereItsVictimStood() {
        double[] at = GormRain.next(3, 4, 0, 0, List.of(), HALL, () -> 0.5f);
        assertEquals(3, at[0]);
        assertEquals(4, at[1]);
        // On foot there is time to be out from under it.
        assertTrue(GormRain.FALL * 0.216 > 2 * GormRain.RADIUS);
    }
}
