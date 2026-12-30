package dev.doomforge.murk.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PuffTest {
    /** Looking along z, at something this far ahead and this far to a side. */
    private static boolean reaches(double ahead, double aside) {
        return Puff.reaches(0, 0, 1, aside, 0, ahead);
    }

    @Test void fourBlocksAhead() {
        assertTrue(reaches(1, 0));
        assertTrue(reaches(4, 0));
        assertFalse(reaches(4.1, 0));
        assertFalse(reaches(-1, 0));
    }

    @Test void widerTheFartherItGoes() {
        assertTrue(reaches(3, 2));
        assertFalse(reaches(2, 3));
        assertTrue(reaches(1, 0.6));
        assertFalse(reaches(1, 1.2));
    }

    @Test void rightAtTheMouthItDoesNotAskForAim() {
        assertTrue(reaches(0.3, 0.8));
        assertTrue(Puff.reaches(0, 0, 1, 0, 0, 0));
        assertFalse(reaches(-0.4, 0.8));
    }

    @Test void theLengthOfTheLookDoesNotCount() {
        assertEquals(Puff.reaches(0, 0, 9, 1, 0, 2), Puff.reaches(0, 0, 1, 1, 0, 2));
        assertFalse(Puff.reaches(0, 0, 0, 0, 0, 2));
    }
}
