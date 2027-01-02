package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** A hand that holds on to something while the torso turns. */
class ArmTest {
    private static final PartPose UPRIGHT = PartPose.ZERO;
    private static final Arm HOLDING = new Arm(Quat.of(new PartPose(-100, -10, -4, 0, 0, 0)), Quat.of(new PartPose(-60, 0, 0, 0, 0, 0)), 1);

    private static double apart(double[] a, double[] b) { return Math.hypot(a[0] - b[0], Math.hypot(a[1] - b[1], a[2] - b[2])); }

    @Test void hangingItsFistIsUnderItsShoulder() {
        Arm arm = new Arm(Quat.NONE, Quat.NONE, -1);
        assertArrayEquals(new double[] {-5, 10.5, 0}, arm.fist(UPRIGHT), 1e-9);
        assertArrayEquals(new double[] {-5, 6, 0}, arm.elbow(UPRIGHT), 1e-9);
    }

    @Test void stretchedAheadTheShoulderGoesWithIt() {
        Arm arm = new Arm(Quat.of(new PartPose(-90, 0, 0, 0, 0, 0)), Quat.NONE, -1);
        assertArrayEquals(new double[] {-5, 2, -9.5}, arm.fist(UPRIGHT), 1e-6);
    }

    @Test void withTheSameTorsoItIsTheSameArm() {
        PartPose torso = new PartPose(10, 20, -5, 1, 0, 0);
        Arm same = HOLDING.keeping(torso, torso);
        assertEquals(0, same.upper().from(HOLDING.upper()), 0.01);
        assertEquals(0, same.fore().from(HOLDING.fore()), 0.01);
    }

    @Test void theFistStaysHoweverTheTorsoTurns() {
        for (int y = -40; y <= 40; y += 5) {
            PartPose torso = new PartPose(12, y, -6, 0.5f, 0, -0.5f);
            Arm arm = HOLDING.keeping(UPRIGHT, torso);
            assertEquals(0, apart(HOLDING.fist(UPRIGHT), arm.fist(torso)), 0.05, "turned " + y);
            // The elbow stays on its side: it does not turn inside out.
            assertTrue(apart(HOLDING.elbow(UPRIGHT), arm.elbow(torso)) < 5, "turned " + y);
        }
    }

    @Test void whatIsOutOfReachIsReachedFor() {
        PartPose torso = new PartPose(0, 120, 0, 0, 0, 6);
        Arm arm = HOLDING.keeping(UPRIGHT, torso);
        assertTrue(apart(HOLDING.fist(UPRIGHT), arm.fist(torso)) > 1);
        assertEquals(0, arm.fore().from(Quat.NONE), 12, "all but straight");
    }

    @Test void itGoesSmoothly() {
        Arm before = HOLDING;
        for (double y = 0; y <= 40; y += 0.5) {
            Arm arm = HOLDING.keeping(UPRIGHT, new PartPose(0, (float) y, 0, 0, 0, 0));
            assertTrue(arm.upper().from(before.upper()) < 3 && arm.fore().from(before.fore()) < 3, "at " + y);
            before = arm;
        }
    }
}
