package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrenMindTest {
    private static final OrenTuning T = OrenTuning.defaults();
    private static final long START = 1000;
    private final OrenMind mind = new OrenMind(T, () -> 0.5f, START);

    private static Senses at(double distance) {
        return new Senses(distance, true, true, 0, 0, 3.3, false, false, false, false, true);
    }

    private static Hit slash() { return new Hit(BlowKind.COMBO, WeaponKind.NORMAL, 0, true, 5); }

    /** The first thing he asks for in this time, or null. */
    private Attack asks(long from, int ticks, double distance) {
        for (long now = from; now < from + ticks; now++) {
            Plan plan = mind.think(now, at(distance));
            if (plan.attack() != null) return plan.attack();
        }
        return null;
    }

    private static String first(Attack attack) { return attack.blows().getFirst().id(); }

    private void swears(long now) {
        mind.told(0.5f, false);
        Attack oath = asks(now, 1, 3);
        assertNotNull(oath);
        assertEquals(OrenBlows.OATH, first(oath));
        mind.began(oath, now);
    }

    /** What a strike of the new core says it takes is the price of the common knight. */
    @Test
    void heKeepsHisOwnPrices() {
        mind.answer(new Hit(BlowKind.CRITICAL, WeaponKind.NORMAL, 0, false, 5, new Toll(60, 30)), START);
        PostureTuning own = T.knight().posture();
        assertEquals(1 - own.critical() / own.max(), mind.posture(), 1e-4);
    }

    @Test
    void hisChainOfFourKeepsItsBlowsApartAndHoldsTheLast() {
        List<Blow> four = OrenBlows.four(T).blows();
        assertEquals(4, four.size());
        assertEquals(4, four.stream().map(Blow::id).distinct().count());
        for (int i = 1; i < 4; i++) {
            assertTrue(four.get(i).windup() >= 10, "Another one lands before the last one lets go.");
            assertTrue(four.get(i).parryable());
        }
        assertTrue(four.getLast().windup() > four.get(1).windup());
        assertEquals(0, four.get(2).recovery());
        assertTrue(four.getLast().recovery() > 0);
    }

    @Test
    void hisReachIsTheSameInAllOfThem() {
        for (Blow blow : OrenBlows.four(T).blows()) {
            assertEquals(BlowShape.Kind.CONE, blow.shape().kind());
            assertEquals(T.knight().slashes().reach(), blow.shape().reach(), 0.25);
        }
    }

    @Test
    void heDoesNotSwearWhileHeIsWell() {
        mind.told(0.51f, false);
        for (int i = 0; i < 400; i++) {
            Plan plan = mind.think(START + i, at(3));
            assertTrue(plan.attack() == null || !first(plan.attack()).equals(OrenBlows.OATH));
        }
    }

    @Test
    void nothingReachesHimWhileHeSwears() {
        swears(START);
        assertTrue(mind.swearing());
        for (BlowKind kind : BlowKind.values()) {
            Answer answer = mind.answer(new Hit(kind, WeaponKind.HEAVY, 2, false, 5), START + 5);
            assertEquals(BlowResult.BLOCKED, answer.result(), kind.toString());
            assertFalse(answer.cuts());
            assertEquals(0, answer.through());
        }
        assertEquals(1, mind.posture());
        assertEquals(0, mind.reels(30, START + 5));
    }

    @Test
    void onHisKneeAfterwardsHeTakesItAll() {
        swears(START);
        mind.swear(START + 40);
        assertEquals(1, mind.takes(START + 41));
        assertEquals(BlowResult.LANDS, mind.answer(slash(), START + 41).result());
        mind.ended(false, START + 66);
        assertEquals(T.plate(), mind.takes(START + 67));
    }

    /** Ten small cuts are not ten hits of the chain: a form says what each of its cuts is worth. */
    @Test
    void aFormTakesFromHimWhatItSays() {
        mind.answer(new Hit(BlowKind.FORM, WeaponKind.LIGHT, 0, false, 5, Toll.of(22)), START);
        assertEquals(1 - 11 / T.knight().posture().max(), mind.posture(), 1e-4);
    }

    @Test
    void anOathDoublesWhatAParryTakes() {
        mind.parried(START);
        float once = 1 - mind.posture();
        mind.rest(START);
        swears(START);
        mind.swear(START + 40);
        mind.ended(false, START + 66);
        mind.parried(START + 70);
        assertEquals(2 * once, 1 - mind.posture(), 1e-4);
    }

    @Test
    void theOathEndsAndComesBackIfHeLives() {
        swears(START);
        long in = START + T.oath().windup();
        mind.swear(in);
        mind.ended(false, in + 20);
        assertTrue(mind.sworn(in + T.oath().ticks() - 1));
        long over = in + T.oath().ticks();
        for (long now = in + 21; now < over + T.oath().again(); now++) {
            mind.told(0.4f, false);
            Plan plan = mind.think(now, at(3));
            assertEquals(now < over, mind.sworn(now));
            assertTrue(plan.attack() == null || !first(plan.attack()).equals(OrenBlows.OATH), "Not yet.");
        }
        Attack next = asks(over + T.oath().again(), 2, 3);
        assertEquals(OrenBlows.OATH, first(next));
    }

    @Test
    void whileItHoldsSteelAnswersEverythingHeDoes() {
        swears(START);
        mind.swear(START + 40);
        mind.ended(false, START + 66);
        int attacks = 0;
        for (long now = START + 67; now < START + 40 + T.oath().ticks(); now++) {
            Plan plan = mind.think(now, at(2.5));
            assertNotEquals(Stance.SHINING, mind.stance());
            if (plan.attack() == null) continue;
            attacks++;
            for (Blow blow : plan.attack().blows()) {
                assertNotEquals(BlowPower.UNSTOPPABLE, blow.power());
                assertTrue(blow.parryable());
            }
            mind.began(plan.attack(), now);
            now += plan.attack().blows().stream().mapToInt(Blow::length).sum();
            mind.ended(false, now);
        }
        assertTrue(attacks >= 3, "He presses: " + attacks);
    }

    @Test
    void heWaitsForWhoeverIsGettingUp() {
        mind.told(0.3f, true);
        assertNull(asks(START + 20, 200, 2));
        assertEquals(Stance.COURTESY, mind.stance());
        mind.told(1, false);
        assertNotNull(asks(START + 220, 100, 2));
    }

    @Test
    void heKeepsHisFeetBetterThanAnotherKnightUntilHeIsBroken() {
        assertEquals(18, mind.reels(30, START));
        int parries = 0;
        while (mind.parried(START) == 0) parries++;
        assertTrue(parries >= 5, parries + " parries");
        assertEquals(60, mind.reels(60, START));
        assertEquals(1, mind.takes(START));
    }

    @Test
    void heIsNotTheSameAfterBeingSavedInTheMiddleOfIt() {
        mind.restore(100, 0, START);
        assertTrue(mind.sworn(START + 99));
        assertEquals(100, mind.oathLeft(START));
        assertFalse(mind.sworn(START + 100));
        OrenMind other = new OrenMind(T, () -> 0.5f, START);
        other.restore(0, 1_000_000, START);
        assertEquals(T.oath().again(), other.oathWait(START), "Whatever the file says.");
    }

    @Test
    void whoeverComesBackFindsHimWithoutTheOath() {
        swears(START);
        mind.swear(START + 40);
        mind.rest(START + 60);
        assertFalse(mind.sworn(START + 61));
        assertEquals(T.knight(), mind.tuning());
        swears(START + 70);
    }
}
