package dev.doomforge.bestiary.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.bestiary.core.Stalk.Mood;
import dev.doomforge.bestiary.core.Stalk.Sight;
import org.junit.jupiter.api.Test;

class StalkTest {
    private static final Sight FACED = new Sight(12, 0, true);
    private static final Sight ASIDE = new Sight(12, 80, false);
    private static final Sight BACK = new Sight(12, 170, false);

    private static Mood run(Stalk stalk, Sight sight, int ticks) {
        for (int i = 0; i < ticks; i++) stalk.tick(sight);
        return stalk.mood();
    }

    @Test
    void comesWhenABackIsTurned() {
        Stalk stalk = new Stalk();
        assertEquals(Mood.CIRCLE, run(stalk, BACK, 7), "it makes sure first");
        assertEquals(Mood.RUSH, run(stalk, BACK, 1));
        assertFalse(stalk.bold());
    }

    @Test
    void waitsWhileItCouldBeSeenComing() {
        assertEquals(Mood.CIRCLE, run(new Stalk(), ASIDE, 100));
    }

    @Test
    void aStareDrivesItAway() {
        Stalk stalk = new Stalk();
        assertEquals(Mood.CIRCLE, run(stalk, FACED, 5), "a passing look does not");
        assertEquals(Mood.RETREAT, run(stalk, FACED, 1));
    }

    @Test
    void turningInTimeStopsTheRush() {
        Stalk stalk = new Stalk();
        run(stalk, BACK, 8);
        assertEquals(Mood.RETREAT, run(stalk, new Sight(8, 5, true), Stalk.GLANCE));
        assertEquals(Mood.CIRCLE, run(stalk, new Sight(14, 5, true), 1));
        assertEquals(Mood.CIRCLE, run(stalk, BACK, 20), "it rests before trying again");
        assertEquals(Mood.RUSH, run(stalk, BACK, Stalk.REST));
    }

    @Test
    void turningTooLateDoesNot() {
        Stalk stalk = new Stalk();
        run(stalk, BACK, 8);
        assertEquals(Mood.RUSH, run(stalk, new Sight(4, 5, true), 40));
    }

    @Test
    void afterItsBlowItLeavesAndRests() {
        Stalk stalk = new Stalk();
        run(stalk, BACK, 8);
        stalk.struck();
        assertEquals(Mood.RETREAT, stalk.mood());
        run(stalk, new Sight(11, 170, false), Stalk.REST - 1);
        assertEquals(Mood.CIRCLE, stalk.mood());
        assertEquals(Mood.RUSH, run(stalk, BACK, 8));
    }

    @Test
    void daresFromTheSideWhenItHasWaitedLong() {
        Stalk stalk = new Stalk();
        assertEquals(120, stalk.daresFrom());
        int ticks = 0;
        while (stalk.tick(ASIDE) != Mood.RUSH) ticks++;
        assertTrue(ticks > Stalk.PATIENT && ticks < Stalk.BOLD, "after " + ticks);
    }

    @Test
    void nobodyKeepsItAwayForEverByStaring() {
        Stalk stalk = new Stalk();
        int ticks = 0;
        while (stalk.tick(new Sight(15, 0, true)) != Mood.RUSH) ticks++;
        assertTrue(ticks < Stalk.BOLD + 70, "after " + ticks);
        assertTrue(stalk.bold());
        assertEquals(Mood.RUSH, run(stalk, FACED, 40), "and then a stare is not enough");
    }

    @Test
    void fightsBackWhenCornered() {
        Stalk stalk = new Stalk();
        run(stalk, FACED, 6);
        assertEquals(Mood.RUSH, run(stalk, new Sight(2, 0, true), Stalk.CORNERED));
        assertTrue(stalk.bold());
    }

    @Test
    void neverStaysInARushItCannotFinish() {
        Stalk stalk = new Stalk();
        run(stalk, BACK, 8);
        assertEquals(Mood.RETREAT, run(stalk, BACK, 111));
    }
}
