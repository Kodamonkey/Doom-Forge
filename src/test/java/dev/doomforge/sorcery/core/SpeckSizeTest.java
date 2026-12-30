package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpeckSizeTest {
    /** The largest half width of Minecraft's dust at the scale of the trail of a bolt. */
    private static final float TRAIL = 0.2f * 0.75f * 0.6f;

    /** The share of a view of 70 degrees, 16 by 9, that a square speck in the middle covers. */
    private static double covers(float half, double distance) {
        double high = 2 * distance * Math.tan(Math.toRadians(35));
        return 4 * half * half / (high * high * 16 / 9);
    }

    @Test
    void asItWasOneSpeckHidWhatIsInFront() {
        assertTrue(covers(TRAIL, 0.3) > 0.08);
    }

    /** The twelve of the burst and the eight of the last two ticks of the trail, with none behind another. */
    @Test
    void aBoltInTheFaceNeverHidesTheRest() {
        for (double distance = 0.02; distance < 3; distance += 0.02) {
            double all = 20 * covers(SpeckSize.cap(3 * TRAIL, distance, SpeckSize.WIDEST), distance);
            assertTrue(all < 0.08, distance + ": " + all);
        }
    }

    @Test
    void fromAfarNothingChanges() {
        assertEquals(TRAIL, SpeckSize.cap(TRAIL, 2.01, SpeckSize.WIDEST));
        assertEquals(TRAIL, SpeckSize.cap(TRAIL, 30, SpeckSize.WIDEST));
    }
}
