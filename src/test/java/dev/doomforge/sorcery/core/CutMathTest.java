package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CutMathTest {
    static final Vec NORTH = new Vec(0, 0, -1);
    static final Vec FROM = new Vec(0, 1.3, 0);
    static final Vec TO = new Vec(0, 1.3, -1);

    private static Box body(double x, double y, double z) {
        return new Box(new Vec(x - 0.3, y, z - 0.3), new Vec(x + 0.3, y + 1.9, z + 0.3));
    }

    private static boolean crosses(Box body, double roll) {
        return CutMath.crosses(body, FROM, TO, CutMath.side(NORTH, roll), 1.2);
    }

    @Test void touchesWhoeverIsAsWideAsItGoes() {
        assertTrue(crosses(body(0, 0, -0.5), 0));
        assertTrue(crosses(body(1.4, 0, -0.5), 0));
        assertTrue(crosses(body(-1.4, 0, -0.5), 0));
        assertFalse(crosses(body(1.6, 0, -0.5), 0));
    }

    @Test void onlyWhileItGoesByThem() {
        assertFalse(crosses(body(0, 0, 0.4), 0));
        assertFalse(crosses(body(0, 0, -1.4), 0));
        assertTrue(crosses(body(0, 0, -1.2), 0));
    }

    @Test void goesOverTheVeryLowAndUnderTheVeryHigh() {
        assertFalse(crosses(new Box(new Vec(-0.3, 0, -0.8), new Vec(0.3, 0.9, -0.2)), 0));
        assertFalse(crosses(body(0, 1.7, -0.5), 0));
    }

    @Test void itsTiltLiftsTheRightEnd() {
        Vec side = CutMath.side(NORTH, 30);
        assertEquals(Math.cos(Math.toRadians(30)), side.x(), 1e-9);
        assertEquals(0.5, side.y(), 1e-9);
        Box highRight = new Box(new Vec(0.8, 1.9, -0.8), new Vec(1.1, 2.4, -0.2));
        assertTrue(crosses(highRight, 35));
        assertFalse(crosses(highRight, 0));
        assertFalse(crosses(highRight, -35));
    }

    @Test void aCutThrownStraightDownStillHasTwoHorns() {
        Vec side = CutMath.side(new Vec(0, -1, 0), 20);
        assertEquals(1, side.length(), 1e-9);
        assertEquals(0, side.y(), 1e-9);
    }

    @Test void oneThatDoesNotMoveTouchesNobody() {
        assertFalse(CutMath.crosses(body(0, 0, 0), FROM, FROM, CutMath.side(NORTH, 0), 1.2));
    }
}
