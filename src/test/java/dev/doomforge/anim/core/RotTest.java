package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RotTest {
    static final double E = 1e-5;

    static void assertVec(double x, double y, double z, double[] got) {
        assertArrayEquals(new double[] {x, y, z}, got, E);
    }

    @Test void turnsAboutEachAxis() {
        assertVec(0, 0, 1, Rot.ofDegrees(90, 0, 0).apply(0, 1, 0));
        assertVec(0, 0, -1, Rot.ofDegrees(0, 90, 0).apply(1, 0, 0));
        assertVec(0, 1, 0, Rot.ofDegrees(0, 0, 90).apply(1, 0, 0));
    }

    @Test void appliesXThenYThenZLikeTheModel() {
        double[] step = Rot.ofDegrees(30, 0, 0).apply(1, 2, 3);
        step = Rot.ofDegrees(0, 40, 0).apply(step[0], step[1], step[2]);
        step = Rot.ofDegrees(0, 0, 50).apply(step[0], step[1], step[2]);
        assertVec(step[0], step[1], step[2], Rot.ofDegrees(30, 40, 50).apply(1, 2, 3));
    }

    @Test void anglesComeBack() {
        float[] a = Rot.ofDegrees(-130, 35, 25).angles();
        assertArrayEquals(new double[] {-130, 35, 25}, degrees(a), 1e-3);
    }

    @Test void anglesAtGimbalLockGiveTheSameTurn() {
        for (float y : new float[] {90, -90}) {
            Rot r = Rot.ofDegrees(20, y, 35);
            float[] a = r.angles();
            double[] want = r.apply(1, 2, 3);
            assertVec(want[0], want[1], want[2], Rot.ofRadians(a[0], a[1], a[2]).apply(1, 2, 3));
        }
    }

    @Test void timesAppliesTheRightOneFirst() {
        Rot a = Rot.ofDegrees(0, 90, 0);
        Rot b = Rot.ofDegrees(90, 0, 0);
        double[] v = b.apply(1, 2, 3);
        double[] want = a.apply(v[0], v[1], v[2]);
        assertVec(want[0], want[1], want[2], a.times(b).apply(1, 2, 3));
    }

    private static double[] degrees(float[] r) {
        return new double[] {Math.toDegrees(r[0]), Math.toDegrees(r[1]), Math.toDegrees(r[2])};
    }
}
