package dev.doomforge.candle.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.candle.core.ArcherMind.Step;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.rival.core.PostureTuning;
import org.junit.jupiter.api.Test;

class CandleMindsTest {
    private final ArcherMind archer = new ArcherMind();
    private final SergeantMind sergeant = new SergeantMind();

    @Test
    void anArrowEverySixtyTicksAndEveryFortyAgainstWhoeverStandsHigh() {
        assertTrue(archer.shoots(9, true, false, 100));
        archer.shot(100, false);
        assertFalse(archer.shoots(9, true, false, 159));
        assertTrue(archer.shoots(9, true, false, 160));
        archer.shot(200, true);
        assertFalse(archer.shoots(9, true, false, 239));
        assertTrue(archer.shoots(9, true, false, 240));
    }

    @Test
    void itShootsWhoeverItSeesAndIsNeitherFarNorAtItsSide() {
        assertFalse(archer.shoots(9, false, false, 0));
        assertFalse(archer.shoots(15, true, false, 0));
        assertFalse(archer.shoots(2, true, false, 0));
    }

    @Test
    void anOrderBringsTheNextArrowForward() {
        archer.shot(100, false);
        archer.ordered();
        assertTrue(archer.shoots(9, true, false, 123));
        archer.shot(123, true);
        assertFalse(archer.shoots(9, true, false, 140), "One order, one arrow.");
    }

    @Test
    void oneCutAndThenRoom() {
        assertTrue(archer.cuts(100));
        archer.cut(100);
        assertFalse(archer.cuts(159));
        assertFalse(archer.shoots(4, true, true, 159), "Not even an arrow.");
        assertTrue(archer.cuts(160));
    }

    @Test
    void fromTooNearItGivesGroundBetweenTwoArrows() {
        archer.shot(100, false);
        assertFalse(archer.shoots(4, true, false, 189));
        assertTrue(archer.shoots(4, true, false, 190));
        assertTrue(archer.shoots(4, true, true, 160), "Nobody comes down to it from a wall.");
    }

    @Test
    void itKeepsItsDistance() {
        assertEquals(Step.BACK, archer.step(4, true));
        assertEquals(Step.STAY, archer.step(9, true));
        assertEquals(Step.NEARER, archer.step(14, true));
        assertEquals(Step.NEARER, archer.step(9, false));
    }

    @Test
    void theBellNeedsRoomOrAWound() {
        assertFalse(sergeant.rings(10, 8, 1, 10), "The fight has only begun.");
        assertTrue(sergeant.rings(SergeantMind.RINGS_AFTER, 8, 1, 100));
        assertFalse(sergeant.rings(200, 3, 1, 100), "They are upon it.");
        assertTrue(sergeant.rings(200, 3, 0.6, 100));
        assertFalse(sergeant.rings(200, 11.5, 0.5, 100), "Its blow is given up from so far.");
    }

    @Test
    void theBellRingsOnce() {
        sergeant.rang();
        assertFalse(sergeant.rings(500, 8, 0.3, 1000));
    }

    @Test
    void aBellCutShortIsTriedAgainLater() {
        sergeant.bellCut(100);
        assertFalse(sergeant.rings(500, 8, 1, 199));
        assertTrue(sergeant.rings(500, 8, 1, 200));
    }

    @Test
    void anOrderEveryFiveSeconds() {
        assertTrue(sergeant.orders(true, 0));
        assertFalse(sergeant.orders(false, 0));
        sergeant.ordered(0);
        assertFalse(sergeant.orders(true, 99));
        assertTrue(sergeant.orders(true, 100));
    }

    /** It has no guard: what a blow takes is what it would take from a rival caught without its own. */
    @Test
    void everyBlowWearsItOut() {
        PostureTuning t = PostureTuning.defaults().withMax(Soldier.POSTURE);
        for (BlowKind kind : BlowKind.values()) {
            assertTrue(SergeantMind.toll(kind, null, t) > 0, kind.toString());
        }
        assertEquals(t.critical(), SergeantMind.toll(BlowKind.CRITICAL, null, t));
        assertEquals(5, SergeantMind.toll(BlowKind.COMBO, new Toll(17, 5), t), "What the strike says goes first.");
    }
}
