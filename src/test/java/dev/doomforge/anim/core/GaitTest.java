package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class GaitTest {
    static final Motion.Now WALK = new Motion.Now(1, 0, 0.86f, 0, 0, 0, 0, 0);
    static final Motion.Now SPRINT = new Motion.Now(1, 0, 1, 0, 1, 0, 0, 0);
    static final Motion.Now BACK = new Motion.Now(-1, 0, 0.86f, 1, 0, 0, 0, 0);
    static final Motion.Now LEFT = new Motion.Now(0, 1, 0.86f, 0, 0, 0, 0, 0);
    /** An edge of the sole may be this far under the ground, or over it. */
    static final double SUNK = Leg.SUNK + 0.15;
    /** The right leg goes forward from 0 to pi and carries the body from there to 2 pi. */
    static final double RIGHT_SWINGS = Math.PI / 2;

    static Gait idle(double age) { return Gait.of(0, 0, false, age, Motion.Now.STILL); }
    static Gait walk(double phase) { return Gait.of(phase, 0.86f, false, 0, WALK); }

    /** Height over the ground of the lowest edge of the sole, in pixels. */
    static double height(Gait g, Leg leg, double hip) {
        double low = -99;
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                low = Math.max(low, point(leg, x, Leg.HALF, z)[1]);
            }
        }
        return hip - g.drop() - low;
    }

    /** Where the foot is from the hip: x to the left, y down, z back, like the model. */
    static double[] foot(Leg leg) { return point(leg, 0, Leg.HALF, 0); }

    /** A point of the lower half, given from the knee. */
    static double[] point(Leg leg, double x, double y, double z) {
        double[] shin = Rot.ofDegrees(leg.shin(), 0, 0).apply(x, y, z);
        return Rot.ofDegrees(leg.thighX(), 0, leg.thighZ()).apply(shin[0], shin[1] + Leg.HALF, shin[2]);
    }

    @Test void legsReachWhatTheyAreAskedTo() {
        double[] foot = foot(Leg.to(3, 2, 9, 12));
        assertArrayEquals(new double[] {2, 9, -3}, foot, 1e-4);
        assertEquals(11, Math.sqrt(java.util.Arrays.stream(foot(Leg.to(9, 0, 12, 11))).map(v -> v * v).sum()), 1e-4);
    }
    @Test void aTiltedFootStandsOnItsEdge() {
        for (double[] to : new double[][] {{-7, 0, 10}, {6, 0, 10}, {0, 5, 9}, {-4, 2, 4}}) {
            Leg leg = Leg.standing(to[0], to[1], to[2], 11.85);
            double low = -99;
            for (int x = -2; x <= 2; x += 4) {
                for (int z = -2; z <= 2; z += 4) low = Math.max(low, point(leg, x, Leg.HALF, z)[1]);
            }
            assertEquals(to[2] + Leg.SUNK, low, 0.2, java.util.Arrays.toString(to));
            assertEquals(-to[0], foot(leg)[2], 0.3); // and still where it was asked to
        }
    }
    @Test void oneFootIsAlwaysOnTheGroundUnlessRunning() {
        for (Motion.Now m : new Motion.Now[] {WALK, BACK, LEFT}) {
            for (boolean crouching : new boolean[] {false, true}) {
                for (double p = 0; p < 2 * Math.PI; p += 0.1) {
                    Gait g = Gait.of(p, crouching ? 0.3f : 0.86f, crouching, 0, m);
                    double hip = crouching ? Gait.CROUCHED_HIP : Gait.HIP;
                    double low = Math.min(height(g, g.right(), hip), height(g, g.left(), hip));
                    assertEquals(0, low, SUNK, m + " " + crouching + " " + p);
                }
            }
        }
    }
    @Test void standingIsAlmostStraightWithBothFeetDown() {
        for (double age = 0; age < 200; age += 7) {
            Gait g = idle(age);
            assertTrue(g.right().shin() > 5 && g.right().shin() < 22, "" + g.right().shin());
            assertEquals(0, height(g, g.right(), Gait.HIP), SUNK);
            assertEquals(0, height(g, g.left(), Gait.HIP), SUNK);
        }
    }
    @Test void theKneeBendsOnTheLegThatSwings() {
        Gait g = walk(RIGHT_SWINGS);
        assertTrue(g.right().shin() > 55, "" + g.right().shin());
        assertTrue(g.left().shin() < 30, "" + g.left().shin());
        assertEquals(0, height(g, g.left(), Gait.HIP), SUNK);
        assertTrue(height(g, g.right(), Gait.HIP) > 1.5);
        g = walk(RIGHT_SWINGS + Math.PI);
        assertTrue(g.left().shin() > 55 && g.right().shin() < 30);
    }
    @Test void legsGoWithMinecraftsArms() {
        assertTrue(foot(walk(0).right())[2] > 4);
        assertTrue(foot(walk(Math.PI).right())[2] < -4);
        Gait back = Gait.of(0, 0.86f, false, 0, BACK);
        assertTrue(foot(back.right())[2] > 4);
    }
    @Test void backwardsTheOtherLegSwings() {
        Gait g = Gait.of(RIGHT_SWINGS, 0.86f, false, 0, BACK);
        assertTrue(g.left().shin() > 55 && g.right().shin() < 30);
    }
    @Test void sidewaysTheLegsOpenAndNeverCross() {
        for (double p = 0; p < 2 * Math.PI; p += 0.1) {
            Gait g = Gait.of(p, 0.86f, false, 0, LEFT);
            double right = -1.9 + foot(g.right())[0];
            double left = 1.9 + foot(g.left())[0];
            assertTrue(left - right > 3.6, p + ": " + (left - right));
        }
    }
    @Test void feetNeverSink() {
        for (float amount = 0; amount <= 1; amount += 0.1f) {
            for (double p = 0; p < 2 * Math.PI; p += 0.1) {
                for (Motion.Now m : new Motion.Now[] {WALK, SPRINT, BACK, LEFT, Motion.Now.STILL}) {
                    for (boolean crouching : new boolean[] {false, true}) {
                        Gait g = Gait.of(p, amount, crouching, 0, m);
                        double hip = crouching ? Gait.CROUCHED_HIP : Gait.HIP;
                        double low = Math.min(height(g, g.right(), hip), height(g, g.left(), hip));
                        assertTrue(low > -SUNK && low < 5, amount + " " + p + ": " + low);
                    }
                }
            }
        }
    }
    @Test void crouchingBendsTheKneesWithTheFeetDown() {
        Gait g = Gait.of(0, 0, true, 0, Motion.Now.STILL);
        assertTrue(g.right().shin() > 60);
        assertEquals(0, height(g, g.right(), Gait.CROUCHED_HIP), SUNK);
        g = Gait.of(RIGHT_SWINGS, 0.26f, true, 0, WALK);
        assertEquals(0, height(g, g.left(), Gait.CROUCHED_HIP), SUNK);
        assertTrue(height(g, g.right(), Gait.CROUCHED_HIP) > 0.8);
    }
    @Test void elbowsBendMoreTheFasterYouGo() {
        float idle = idle(0).rightElbow();
        float walk = (walk(0).rightElbow() + walk(0).leftElbow()) / 2;
        Gait s = Gait.of(0, 1, false, 0, SPRINT);
        float sprint = (s.rightElbow() + s.leftElbow()) / 2;
        assertTrue(idle > 2 && idle < 15 && walk > idle + 8 && sprint > walk + 25, idle + " " + walk + " " + sprint);
        assertTrue(s.lean() > walk(0).lean() + 4);
    }
    @Test void theShoulderGoesWithTheOppositeLeg() {
        assertTrue(walk(Math.PI).twist() > 2, "right leg forward, left shoulder forward");
        assertTrue(walk(0).twist() < -2);
    }
    @Test void inTheAirTheLegsHangLoose() {
        Gait up = Gait.of(1, 0, false, 0, new Motion.Now(1, 0, 0, 0, 0, 1, 1, 0));
        Gait down = Gait.of(1, 0, false, 0, new Motion.Now(1, 0, 0, 0, 0, 1, -1, 0));
        for (Gait g : new Gait[] {up, down}) {
            assertTrue(g.right().shin() > 20 && g.left().shin() > 20);
            assertTrue(Math.abs(g.right().thighX() - g.left().thighX()) > 8);
        }
        assertTrue(down.armsOut() > up.armsOut() + 5);
    }
    @Test void landingGivesAtTheKnees() {
        Gait g = Gait.of(0, 0, false, 0, new Motion.Now(1, 0, 0, 0, 0, 0, 0, 1));
        assertTrue(g.right().shin() > 45);
        assertEquals(0, height(g, g.right(), Gait.HIP), SUNK);
    }
    @Test void nothingJumps() {
        for (Motion.Now m : new Motion.Now[] {WALK, SPRINT, BACK, LEFT}) {
            Gait before = Gait.of(0, m.speed(), false, 0, m);
            for (double p = 0.02; p < 4 * Math.PI; p += 0.02) {
                Gait g = Gait.of(p, m.speed(), false, 0, m);
                assertEquals(before.right().shin(), g.right().shin(), 8, "" + p);
                assertEquals(before.right().thighX(), g.right().thighX(), 8, "" + p);
                before = g;
            }
        }
    }
}
