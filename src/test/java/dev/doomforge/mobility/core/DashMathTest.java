package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class DashMathTest {
    static void assertDir(double x, double z, Dir d) {
        assertEquals(x, d.x(), 1e-4);
        assertEquals(z, d.z(), 1e-4);
    }

    @Test void forwardAtYawZeroIsPlusZ()   { assertDir(0, 1, DashMath.direction(0f, 1f, 0f)); }
    @Test void forwardAtYaw90IsMinusX()    { assertDir(-1, 0, DashMath.direction(90f, 1f, 0f)); }
    @Test void strafeLeftAtYawZeroIsPlusX(){ assertDir(1, 0, DashMath.direction(0f, 0f, 1f)); }
    @Test void backwardAtYawZeroIsMinusZ() { assertDir(0, -1, DashMath.direction(0f, -1f, 0f)); }
    @Test void diagonalIsNormalized()      { assertDir(0.7071, 0.7071, DashMath.direction(0f, 1f, 1f)); }
    @Test void noInputMeansForward()       { assertDir(-0.7071, 0.7071, DashMath.direction(45f, 0f, 0f)); }
    @Test void sanitizeNormalizes()        { assertDir(0.6, 0.8, DashMath.sanitize(3f, 4f)); }
    @Test void sanitizeRejectsGarbage() {
        assertTrue(DashMath.sanitize(Float.NaN, 1f).isZero());
        assertTrue(DashMath.sanitize(Float.POSITIVE_INFINITY, 0f).isZero());
        assertTrue(DashMath.sanitize(0f, 0f).isZero());
    }
    @Test void clampScalesDown()           { assertDir(0.3, 0.4, DashMath.clampHorizontal(0.6, 0.8, 0.5)); }
    @Test void clampLeavesSlowAlone()      { assertDir(0.1, 0.1, DashMath.clampHorizontal(0.1, 0.1, 0.25)); }
}
