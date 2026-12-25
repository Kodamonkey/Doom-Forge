package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.rival.core.SpawnRule.Place;
import org.junit.jupiter.api.Test;

class SpawnRuleTest {
    private static final SpawnRule RULE = SpawnRule.defaults();

    @Test
    void neverTwoWithinTwentyMinutes() {
        assertFalse(RULE.due(23_999, 0, 0));
        assertTrue(RULE.due(24_000, 0, 0));
        assertFalse(RULE.due(24_000, 0, 0.5f));
        assertFalse(RULE.due(1_000_000, SpawnRule.NEVER, 0), "The clock starts when somebody arrives.");
    }

    @Test
    void onlyWhereNothingKeepsItAway() {
        assertTrue(SpawnRule.fits(new Place(true, 0, false, false, false)));
        assertFalse(SpawnRule.fits(new Place(false, 0, false, false, false)));
        assertFalse(SpawnRule.fits(new Place(true, 1, false, false, false)));
        assertFalse(SpawnRule.fits(new Place(true, 0, true, false, false)));
        assertFalse(SpawnRule.fits(new Place(true, 0, false, true, false)));
        assertFalse(SpawnRule.fits(new Place(true, 0, false, false, true)));
    }
}
