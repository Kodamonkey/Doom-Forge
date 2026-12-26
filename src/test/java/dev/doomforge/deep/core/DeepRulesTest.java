package dev.doomforge.deep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.BlowKind;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** The small rules of the hall: channels, posture, wounds, echoes, marks, the life of the hall and the ending. */
class DeepRulesTest {
    @Test
    void channelsWarnBurnAndRestAndNeverRepeat() {
        ChannelClock clock = new ChannelClock();
        Random dice = new Random(1);
        assertFalse(clock.tick(true, dice));
        clock.light();
        int last = -1, warned = 0, burned = 0;
        for (int i = 0; i < 20000; i++) {
            boolean changed = clock.tick(true, dice);
            if (clock.stage() == ChannelClock.Stage.WARN) warned++;
            if (clock.stage() == ChannelClock.Stage.BURN) {
                if (changed) {
                    assertEquals(ChannelClock.WARN, warned);
                    assertNotEquals(last, clock.third());
                    last = clock.third();
                    warned = 0;
                    burned++;
                }
            }
        }
        assertTrue(burned > 50);
        clock.cool();
        assertEquals(-1, clock.untilFire());
    }

    @Test
    void channelsWaitForWhatIsOnItsWay() {
        ChannelClock clock = new ChannelClock();
        clock.light();
        for (int i = 0; i < 500; i++) clock.tick(false, new Random(1));
        assertEquals(ChannelClock.Stage.REST, clock.stage());
    }

    @Test
    void sixParriesBreakHim() {
        VhalPosture posture = new VhalPosture(200);
        int parries = 1;
        while (!posture.parried()) parries++;
        assertEquals(6, parries);
        assertEquals(1, posture.share());
    }

    @Test
    void postureComesBackOnlyInPeace() {
        VhalPosture posture = new VhalPosture(200);
        posture.parried();
        for (int i = 0; i < 60; i++) posture.tick();
        assertEquals(165, posture.left());
        for (int i = 0; i < 200; i++) posture.tick();
        assertEquals(200, posture.left());
    }

    @Test
    void blowsOnlyWearHisPostureWhenHeGuards() {
        assertEquals(0, VhalPosture.cost(BlowKind.COMBO, WeaponKind.NORMAL, 0, false));
        assertEquals(8, VhalPosture.cost(BlowKind.COMBO, WeaponKind.NORMAL, 0, true));
        assertEquals(15, VhalPosture.cost(BlowKind.COMBO, WeaponKind.HEAVY, 2, true));
        assertEquals(60, VhalPosture.cost(BlowKind.CRITICAL, WeaponKind.NORMAL, 0, true));
        assertEquals(0, VhalPosture.cost(BlowKind.SECOND_EDGE, WeaponKind.LIGHT, 0, true), "it goes with the hit it follows");
    }

    @Test
    void arrowsFromAfarAreBattedAwayUnlessHeIsHelpless() {
        VhalTuning t = VhalTuning.defaults();
        assertEquals(0, VhalWounds.share(t, true, false, VhalWounds.Means.ARROW, 12));
        assertEquals(0, VhalWounds.share(t, false, false, VhalWounds.Means.BOLT, 12));
        assertTrue(VhalWounds.share(t, false, true, VhalWounds.Means.BOLT, 12) > 0);
        assertTrue(VhalWounds.share(t, true, false, VhalWounds.Means.HAND, 3) > VhalWounds.share(t, false, false, VhalWounds.Means.HAND, 3));
        assertTrue(VhalWounds.share(t, true, false, VhalWounds.Means.ARROW, 5) < VhalWounds.share(t, true, false, VhalWounds.Means.BOLT, 5));
    }

    @Test
    void theEchoGrowsUpToFiveTimes() {
        EchoRule rule = EchoRule.defaults();
        assertEquals(1, rule.health(0));
        assertEquals(1.5, rule.health(1));
        assertEquals(1.25, rule.harm(1));
        assertEquals(3.5, rule.health(5));
        assertEquals(rule.health(5), rule.health(40));
        assertEquals(2.25, rule.harm(9));
    }

    @Test
    void marksCoverWhatTheyShow() {
        assertTrue(MarkShape.disc(2).covers(1, 1, 0));
        assertFalse(MarkShape.disc(2).covers(2, 1, 0));
        assertFalse(MarkShape.disc(2).covers(0, 0, 1));
        MarkShape strip = MarkShape.strip(9, 1.6);
        assertTrue(strip.covers(8, -0.7, 0));
        assertFalse(strip.covers(-0.5, 0, 0));
        assertFalse(strip.covers(4, 0.9, 0));
        assertTrue(MarkShape.third(HallPlan.third(10, 3)).covers(10, 3, 0));
        assertFalse(MarkShape.third((HallPlan.third(10, 3) + 1) % 3).covers(10, 3, 0));
    }

    @Test
    void theHallLivesFromTheFirstStepToTheLast() {
        HallState hall = new HallState();
        assertEquals(HallState.Order.NOTHING, hall.tick(false, false, false, false));
        assertEquals(HallState.Order.PREPARE, hall.tick(true, true, false, false));
        assertEquals(HallState.Order.NOTHING, hall.tick(true, true, true, false));
        assertEquals(HallState.Order.CLOSE, hall.tick(true, true, true, true));
        assertEquals(HallState.Now.FIGHT, hall.now());
        hall.won();
        assertEquals(HallState.Order.NOTHING, hall.tick(true, true, false, false));
        assertEquals(HallState.Now.ENDING, hall.now());
    }

    @Test
    void whoStaysAfterTheEndKeepsNobodyOut() {
        HallState hall = new HallState();
        hall.tick(true, true, false, false);
        assertFalse(hall.busy(0));
        hall.tick(true, true, true, true);
        assertTrue(hall.busy(0));
        hall.won();
        for (int tick = 1; tick <= EndingScript.OVER; tick++) {
            hall.tick(true, true, false, false);
            assertTrue(hall.busy(tick), "while the end is told");
        }
        assertFalse(hall.busy(EndingScript.OVER + 1));
        hall.again();
        assertEquals(HallState.Order.PREPARE, hall.tick(true, true, false, false));
        assertEquals(HallState.Now.WAITING, hall.now());
    }

    @Test
    void whenNobodyIsLeftTheFightIsForgotten() {
        HallState hall = new HallState();
        hall.tick(true, true, false, false);
        hall.tick(true, true, true, true);
        HallState.Order last = HallState.Order.NOTHING;
        for (int i = 0; i < 40 && last == HallState.Order.NOTHING; i++) last = hall.tick(false, false, true, true);
        assertEquals(HallState.Order.CLEAR, last);
        assertEquals(HallState.Now.EMPTY, hall.now());
        assertEquals(HallState.Order.PREPARE, hall.tick(true, true, false, false));
    }

    @Test
    void someoneWhoOnlyWatchesDoesNotKeepTheFight() {
        HallState hall = new HallState();
        hall.tick(true, true, false, false);
        hall.tick(true, true, true, true);
        HallState.Order last = HallState.Order.NOTHING;
        for (int i = 0; i < 40 && last == HallState.Order.NOTHING; i++) last = hall.tick(true, false, true, true);
        assertEquals(HallState.Order.PREPARE, last);
        assertEquals(HallState.Now.WAITING, hall.now());
    }

    @Test
    void theEndingGoesInOrder() {
        int blows = 0;
        EndingScript.Beat last = EndingScript.Beat.NONE;
        for (int tick = 0; tick <= EndingScript.OVER; tick++) {
            EndingScript.Beat beat = EndingScript.at(tick);
            if (beat == EndingScript.Beat.NONE) continue;
            assertTrue(beat.ordinal() >= last.ordinal());
            if (beat == EndingScript.Beat.HAMMERED) blows++;
            last = beat;
        }
        assertEquals(3, blows);
        assertEquals(EndingScript.Beat.LIGHT, last);
        assertEquals(0, EndingScript.finished(EndingScript.RISE));
        assertEquals(1, EndingScript.finished(EndingScript.GIVEN));
    }

    @Test void fivePerfectParriesBreakVhalAndFiveCommonOnesDoNot() {
        VhalPosture posture = new VhalPosture(200);
        for (int i = 0; i < 4; i++) assertFalse(posture.parried(Parry.PERFECT));
        assertTrue(posture.parried(Parry.PERFECT));
        VhalPosture other = new VhalPosture(200);
        for (int i = 0; i < 5; i++) assertFalse(other.parried(Parry.NORMAL));
    }
}
