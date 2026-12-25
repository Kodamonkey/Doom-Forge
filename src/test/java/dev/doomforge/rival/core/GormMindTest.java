package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.Attack;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class GormMindTest {
    private static final GormTuning T = GormTuning.defaults();
    private final SplittableRandom dice = new SplittableRandom(4);
    private long now = 1000;
    private final GormMind mind = new GormMind(T, () -> (float) dice.nextDouble(), now);

    private static Senses at(double distance, boolean sees, boolean front) {
        return new Senses(distance, sees, front, 0, 0, 3.6, false, false, false, false, true);
    }

    /** What he starts next against somebody who stays there. */
    private Attack next(Senses s) {
        for (int i = 0; i < 1000; i++) {
            Plan plan = mind.think(++now, s);
            if (plan.attack() != null) {
                mind.began(plan.attack(), now);
                return plan.attack();
            }
        }
        return null;
    }

    private String id(Attack attack) { return attack.blows().getFirst().id(); }

    private void over(Attack attack) {
        now += attack.lastImpact() + attack.blows().getLast().recovery();
        mind.ended(false, now);
    }

    @Test
    void runsAtWhoeverIsFarAndInSight() {
        assertEquals(GormBlows.CHARGE, id(next(at(10, true, true))));
    }

    @Test
    void neverRunsAtWhoeverHeCannotSee() {
        for (int i = 0; i < 20; i++) {
            Attack attack = next(at(10, false, true));
            assertEquals(GormBlows.RAIN, id(attack));
            over(attack);
        }
    }

    @Test
    void neverRunsWhileTheFloorBurns() {
        for (int i = 0; i < 200; i++) {
            Attack attack = next(at(10, true, true));
            long began = now;
            over(attack);
            if (id(attack).equals(GormBlows.RAIN)) {
                long out = began + attack.firstImpact() + GormRain.lasts(false) + GormRain.EMBERS;
                Attack then = next(at(10, true, true));
                assertTrue(now + then.firstImpact() > out, "he runs at " + now + " and it burns until " + out);
                over(then);
            }
        }
    }

    @Test
    void noBlowLandsWithTheLastBall() {
        mind.feel(0.4);
        for (int i = 0; i < 200; i++) {
            Attack attack = next(at(10, false, true));
            long balls = now + attack.firstImpact() + GormRain.lasts(true);
            over(attack);
            Attack then = next(at(3, true, true));
            assertTrue(now + then.firstImpact() >= balls + GormMind.CLEARANCE, "lands " + (now + then.firstImpact()) + ", balls " + balls);
            over(then);
        }
    }

    @Test
    void theShockIsGoneBeforeTheNextBlowLands() {
        int life = 1;
        while (!GormBlows.WAVE.over(life)) life++;
        for (boolean loose : new boolean[] {false, true}) {
            Attack stomp = mind.blows().stomp(loose);
            for (int i = 1; i < stomp.blows().size(); i++) {
                assertTrue(stomp.blows().get(i - 1).recovery() + stomp.blows().get(i).windup() > life);
            }
            assertTrue(stomp.blows().getLast().recovery() + mind.blows().sweep(false).firstImpact() > life);
        }
    }

    @Test
    void whoeverStandsBehindGetsTheFoot() {
        for (int i = 0; i < 20; i++) {
            Attack attack = next(at(2.5, true, false));
            assertEquals(GormBlows.STOMP, id(attack));
            over(attack);
        }
    }

    @Test
    void neverTheSameThreeTimesInFront() {
        String before = "";
        int row = 0;
        for (int i = 0; i < 300; i++) {
            Attack attack = next(at(3, true, true));
            row = id(attack).equals(before) ? row + 1 : 1;
            before = id(attack);
            assertTrue(row <= 2, before);
            over(attack);
        }
    }

    @Test
    void aPillarLeavesHimOpenAndHeGetsUpStamping() {
        next(at(10, true, true));
        assertEquals(T.openTicks(), mind.crashed(now));
        assertTrue(mind.open());
        for (int i = 1; i < T.openTicks(); i++) {
            mind.endure(++now, at(3, true, true), true);
            assertTrue(mind.open());
        }
        Attack attack = next(at(3, true, true));
        assertFalse(mind.open());
        assertEquals(GormBlows.STOMP, id(attack));
        assertEquals(1, attack.blows().size());
        assertTrue(attack.firstImpact() >= 20);
    }

    @Test
    void withoutPillarsHeBreaksDownEveryThreeCharges() {
        for (int i = 0; i < 10; i++) {
            assertEquals(0, mind.missed(1, now), "while one stands");
        }
        for (int round = 0; round < 3; round++) {
            assertEquals(0, mind.missed(0, now));
            assertEquals(0, mind.missed(0, now));
            assertEquals(T.openTicks(), mind.missed(0, now));
        }
    }

    @Test
    void halfBrokenHeStrikesTwice() {
        mind.feel(0.9);
        assertFalse(mind.loose());
        mind.feel(0.5);
        mind.feel(0.9);
        assertTrue(mind.loose());
        Attack attack = next(at(3, true, true));
        assertEquals(2, attack.blows().size());
        mind.rest(now);
        assertFalse(mind.loose());
    }

    @Test
    void waitsForItsTurn() {
        Senses s = new Senses(3, true, true, 0, 0, 3.6, false, false, false, false, false);
        for (int i = 0; i < 200; i++) assertNull(mind.think(++now, s).attack());
        assertNotNull(next(at(3, true, true)));
    }
}
