package dev.doomforge.lesson.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StripTest {
    @Test
    void theWindowOfAParryEndsWithTheBlow() {
        Strip strip = Strip.parry(5, 2);
        assertTrue(strip.good(0));
        assertTrue(strip.good(-5));
        assertFalse(strip.good(-6));
        assertFalse(strip.good(1));
        assertTrue(strip.best(-2));
        assertFalse(strip.best(-3));
    }

    @Test
    void theWindowOfTheBeatIsTheOneOfTheStrike() {
        Strip strip = Strip.beat(4, 7);
        assertFalse(strip.good(3));
        assertTrue(strip.good(4));
        assertTrue(strip.good(7));
        assertFalse(strip.good(8));
        assertFalse(strip.best(7), "one is as good as another");
    }

    @Test
    void everythingFallsInsideIt() {
        for (Strip strip : new Strip[] {Strip.parry(5, 2), Strip.beat(4, 7), Strip.beat(7, 10)}) {
            assertEquals(0, strip.along(-1000));
            assertEquals(1, strip.along(1000));
            assertTrue(strip.along(strip.from()) > 0.1, "room to be early");
            assertTrue(strip.along(strip.to()) < 0.9, "and to be late");
            assertTrue(strip.along(strip.from()) < strip.along(strip.to()));
        }
    }
}
