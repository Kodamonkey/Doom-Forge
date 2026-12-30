package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.Bulk.Posture;
import org.junit.jupiter.api.Test;

class BulkTest {
    private static final double DAY = Bulk.light(15);
    private static final double NIGHT = Bulk.light(4);

    /** Ticks until whoever looks straight at it, every four, has found it out; -1 if never. */
    private static int foundAfter(double distance, double cover, double off, double up) {
        double apparent = Bulk.apparent(distance, Bulk.of(cover, Bulk.angle(off), Bulk.height(up)));
        if (apparent > Bulk.FARTHEST) return -1;
        Awareness foe = new Awareness(false, 0);
        for (int now = 1; now <= 400; now++) {
            if (now % 4 == 0) foe.sees(apparent, 4, now);
            if (foe.tick(now) == Awareness.News.STARTLED) return now;
        }
        return -1;
    }

    private static void found(int ticks, double distance, double cover) {
        assertEquals(ticks, foundAfter(distance, cover, 0, 0), 4, distance + " blocks away, " + cover);
    }

    private static void never(double distance, double cover) {
        assertEquals(-1, foundAfter(distance, cover, 0, 0), distance + " blocks away, " + cover);
    }

    @Test void byDay() {
        found(12, 8, Posture.RUNNING.share() * DAY);
        found(30, 16, Posture.STANDING.share() * DAY);
        found(30, 8, Posture.CROUCHING.share() * DAY);
        never(12.1, Posture.CROUCHING.share() * DAY);
    }

    @Test void crouchingInTallGrass() {
        double cover = Posture.CROUCHING.share() * DAY * Bulk.plants(true);
        found(46, 3.5, cover);
        never(3.7, cover);
        assertEquals(0.7, Bulk.plants(false));
    }

    @Test void byNight() {
        found(38, 8, Posture.STANDING.share() * NIGHT);
        never(9.7, Posture.STANDING.share() * NIGHT);
        found(46, 4.7, Posture.CROUCHING.share() * NIGHT);
        never(4.9, Posture.CROUCHING.share() * NIGHT);
    }

    /** Standing on a wall of 7, 6 blocks away: the chest is 6.5 over the eyes of a zombie. */
    @Test void onTopOfAWall() {
        double up = Math.toDegrees(Math.atan2(7 + 1.2 - 1.74, 6));
        assertEquals(-1, foundAfter(Math.hypot(6, 7 + 1.2 - 1.74), Posture.STANDING.share() * DAY, 0, up));
    }

    @Test void straightAheadToOneSideAndBehind() {
        assertEquals(1, Bulk.angle(35));
        assertEquals(1, Bulk.angle(-35));
        assertEquals(0.5, Bulk.angle(36));
        assertEquals(0.5, Bulk.angle(-80));
        assertEquals(0, Bulk.angle(81));
        assertEquals(0, Bulk.angle(180));
        assertEquals(1, Bulk.angle(-359), "a turn is a turn");
    }

    @Test void overItsEyes() {
        assertEquals(1, Bulk.height(35));
        assertEquals(1, Bulk.height(-80));
        assertEquals(0.25, Bulk.height(36));
        assertEquals(0, Bulk.height(61));
    }

    @Test void light() {
        assertEquals(1, Bulk.light(10));
        assertEquals(0.7, Bulk.light(9));
        assertEquals(0.7, Bulk.light(5));
        assertEquals(0.4, Bulk.light(4));
        assertEquals(0.4, Bulk.light(0));
    }

    @Test void neverTooSmallNorTooLargeButBehindIsNothing() {
        assertEquals(0.05, Bulk.of(0.001, 1, 1));
        assertEquals(1.2, Bulk.of(3, 1, 1));
        assertEquals(0, Bulk.of(1, 0, 1));
        assertTrue(Bulk.apparent(1, 0) > Bulk.FARTHEST);
        assertFalse(Bulk.apparent(1, 0.05) > Bulk.FARTHEST);
    }

    @Test void whatItLooksAt() {
        assertTrue(Bulk.chest(1.5, true) < 1, "crouching behind one block");
        assertTrue(Bulk.chest(1.8, false) > 1, "standing behind one block");
    }
}
