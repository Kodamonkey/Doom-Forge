package dev.doomforge.grave.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ExperienceTest {
    @Test
    void reachingALevelIsTheSumOfTheOnesBefore() {
        long sum = 0;
        for (int level = 0; level < 400; level++) {
            assertEquals(sum, Experience.toReach(level), "level " + level);
            sum += Experience.toNext(level);
        }
    }

    @Test
    void everyPointComesBack() {
        for (long total = 0; total < 60_000; total++) {
            int level = Experience.level(total);
            int rest = Experience.rest(total);
            assertEquals(total, Experience.toReach(level) + rest);
            // As the player keeps it: a share of the way, in a float.
            assertEquals(total, Experience.total(level, rest / (float) Experience.toNext(level)));
        }
    }

    @Test
    void hugeLevelsDoNotOverflow() {
        long total = Experience.total(100_000, 0.5F);
        assertEquals(100_000, Experience.level(total));
        assertEquals(0, Experience.total(-3, -1));
    }
}
