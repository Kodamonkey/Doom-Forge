package dev.doomforge.deep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.deep.core.HallPlan.Part;
import org.junit.jupiter.api.Test;

class HallPlanTest {
    @Test
    void theBorderIsBesideWhoeverRunsRoundIt() {
        assertTrue(HallPlan.leansOnRim(19.6, -5) && HallPlan.leansOnRim(-13.9, 13.9));
        assertFalse(HallPlan.leansOnRim(0, 3), "beside the anvil");
        assertEquals(0, HallPlan.intoRim(0, 20, 1, 0), 0.01);
        assertEquals(1, HallPlan.intoRim(-14, 14, -0.7071, 0.7071), 0.01);
    }

    @Test
    void hisAnvilBarsTheWayOnlyToWhoeverIsBehindIt() {
        assertTrue(HallPlan.anvilBars(-4.2, 0, 4.3, 0, 0.8), "from one end to the other");
        assertTrue(HallPlan.anvilBars(0, -5, 0, 5, 0.8), "across it");
        assertTrue(HallPlan.anvilBars(-6, 2, 6, 2, 0.8), "with one shoulder");
        assertFalse(HallPlan.anvilBars(-6, 2.5, 6, 2.5, 0.8), "beside it");
        assertFalse(HallPlan.anvilBars(-3.3, 0, -12, 0, 0.8), "from it, with his back to it");
        assertFalse(HallPlan.anvilBars(-10, 0, -2.9, 0, 0.8), "to somebody who leans on it");
        assertFalse(HallPlan.anvilBars(20, -5, 20.7, 3, 0.8), "far from it");
    }

    private static final double RUN = 0.28;

    @Test
    void theFloorIsRoundWholeAndFortyFiveAcross() {
        int across = 0;
        for (int x = -30; x <= 30; x++) {
            if (HallPlan.at(x, 0, 0) != Part.AIR && HallPlan.at(x, 0, 0) != Part.CHAIN) across++;
            for (int z = -30; z <= 30; z++) {
                if (Math.hypot(x, z) <= HallPlan.FLOOR) assertNotEquals(Part.AIR, HallPlan.at(x, 0, z), x + " " + z);
            }
        }
        assertEquals(45, across);
    }

    @Test
    void nothingStandsOnTheFloorButTheAnvil() {
        for (int x = -21; x <= 21; x++) {
            for (int z = -21; z <= 21; z++) {
                if (Math.hypot(x, z) > 20.5) continue;
                for (int up = 1; up <= 6; up++) {
                    boolean anvil = Math.abs(x) <= 3 && Math.abs(z) <= 1 && up <= 2;
                    if (!anvil) assertEquals(Part.AIR, HallPlan.at(x, up, z), x + " " + up + " " + z);
                }
            }
        }
    }

    @Test
    void aLowBorderGoesAllAroundButAtTheGate() {
        for (int degree = 0; degree < 360; degree += 2) {
            boolean stopped = false;
            for (double r = 20; r <= 23; r += 0.1) {
                int x = (int) Math.round(Math.sin(Math.toRadians(degree)) * r), z = (int) Math.round(Math.cos(Math.toRadians(degree)) * r);
                stopped |= HallPlan.at(x, 1, z) == Part.RIM || HallPlan.at(x, 1, z) == Part.CHAIN;
            }
            if (degree > 10 && degree < 350) assertTrue(stopped, "open at " + degree);
        }
        for (int z = 19; z <= 25; z++) {
            assertNotEquals(Part.AIR, HallPlan.at(0, 0, z), "no way to the light at " + z);
            assertEquals(Part.AIR, HallPlan.at(0, 1, z));
            assertEquals(Part.AIR, HallPlan.at(0, 2, z));
        }
    }

    @Test
    void peopleArriveOutOfHisSight() {
        assertTrue(HallPlan.ARRIVAL > VhalTuning.defaults().wakeWithin());
        assertTrue(HallPlan.holds(0, 1, HallPlan.ARRIVAL) && HallPlan.holds(0, 1, HallPlan.EXIT));
    }

    @Test
    void theFloorBearsUpToItsEdgeAndToTheEndOfTheLanding() {
        assertTrue(HallPlan.bears(0, 0) && HallPlan.bears(-20, 5) && HallPlan.bears(0, 25.4) && HallPlan.bears(2.4, 24));
        assertFalse(HallPlan.bears(0, 25.6));
        assertFalse(HallPlan.bears(0, 27));
        assertFalse(HallPlan.bears(24, 0));
        assertFalse(HallPlan.bears(6, 24));
        for (double x = -26; x <= 26; x += 0.25) {
            for (double z = -26; z <= 27; z += 0.25) {
                if (HallPlan.bears(x, z)) assertTrue(HallPlan.holds(x, 0, z), "thrown back from the floor at " + x + " " + z);
            }
        }
    }

    @Test
    void eachThirdIsAThirdOfTheHall() {
        int[] count = new int[HallPlan.THIRDS];
        int all = 0;
        for (int x = -22; x <= 22; x++) {
            for (int z = -22; z <= 22; z++) {
                int third = HallPlan.third(x, z);
                if (third < 0) continue;
                count[third]++;
                all++;
            }
        }
        for (int c : count) assertEquals(1 / 3.0, c / (double) all, 0.02);
    }

    @Test
    void theWarningGivesTimeToWalkOutFromAnywhere() {
        for (double x = -21; x <= 21; x += 0.5) {
            for (double z = -21; z <= 21; z += 0.5) {
                if (HallPlan.third(x, z) < 0) continue;
                assertTrue(HallPlan.wayOut(x, z) + 0.5 < RUN * (ChannelClock.WARN - 10), x + " " + z + ": " + HallPlan.wayOut(x, z));
            }
        }
    }

    @Test
    void nobodyFarBelowOrOutsideIsInTheHall() {
        assertFalse(HallPlan.holds(0, -10, 0));
        assertFalse(HallPlan.holds(30, 2, 0));
        assertFalse(HallPlan.holds(0, 30, 0));
        assertTrue(HallPlan.holds(-21, 1, 3));
        double[] back = HallPlan.backFrom(0, -30);
        assertTrue(HallPlan.holds(back[0], 1, back[1]));
        assertEquals(-HallPlan.ARRIVAL, back[1], 1e-9);
    }
}
