package dev.doomforge.ruin.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** The proof is only worth something if it says no when it has to. */
class ClimbTest {
    /** Two floors with a gap of so many blocks between them, the second one so much higher. */
    private static boolean crosses(int gap, int up) {
        Canvas c = new Canvas(10, -8, 12);
        for (int z = -10; z <= 10; z++) {
            for (int x = -10; x <= 0; x++) {
                c.put(x, -1, z, Mat.BRICK);
            }
            for (int x = gap + 1; x <= 10; x++) {
                c.put(x, up - 1, z, Mat.BRICK);
            }
            for (int x = -10; x <= 10; x++) {
                for (int y = -8; y <= 12; y++) {
                    if (!c.solid(x, y, z)) {
                        c.put(x, y, z, Mat.AIR);
                    }
                }
            }
        }
        return new Climb(c, new Spot(-5, 0, 0)).reaches(gap + 2, up, 0);
    }

    @Test void jumpsShortGapsOnly() {
        assertTrue(crosses(0, 1));
        assertTrue(crosses(2, 0));
        assertTrue(crosses(2, 1));
        assertFalse(crosses(0, 2), "two blocks up need the double jump");
        assertFalse(crosses(3, 0), "it could, just; nobody has to be so exact");
        assertFalse(crosses(5, 0));
        assertTrue(crosses(1, -3));
        assertFalse(crosses(1, -5), "it would hurt");
    }

    @Test void doesNotGoThroughWallsNorLowCeilings() {
        Canvas c = new Canvas(6, -2, 6);
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                c.put(x, -1, z, Mat.BRICK);
                if (x == 0) {
                    for (int y = 0; y <= 6; y++) {
                        c.put(x, y, z, Mat.BRICK);
                    }
                }
            }
        }
        assertFalse(new Climb(c, new Spot(-3, 0, 0)).reaches(3, 0, 0));
        c.put(0, 0, 0, Mat.AIR);
        assertFalse(new Climb(c, new Spot(-3, 0, 0)).reaches(3, 0, 0), "one block high");
        c.put(0, 1, 0, Mat.AIR);
        assertTrue(new Climb(c, new Spot(-3, 0, 0)).reaches(3, 0, 0));
        c.put(0, 0, 0, Mat.BARS);
        assertFalse(new Climb(c, new Spot(-3, 0, 0)).reaches(3, 0, 0));
    }
}
