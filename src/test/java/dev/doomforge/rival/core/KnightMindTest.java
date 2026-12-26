package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class KnightMindTest {
    private static final KnightTuning T = KnightTuning.defaults();
    private float luck = 0.5f;
    private long now = 1000;
    private KnightMind mind = new KnightMind(T, () -> luck, now);

    private static Senses sees(double distance, int swing) {
        return new Senses(distance, true, true, swing, 3, 3.3, false, false, false, false, true);
    }

    private Plan think(Senses s) { return mind.think(++now, s); }

    private Hit hit(BlowKind kind, int index, int age) { return new Hit(kind, WeaponKind.NORMAL, index, true, age); }

    /** The guard goes up at a blow that begins now. */
    private void raise() {
        luck = 0;
        think(sees(3, 7));
        assertEquals(Stance.GUARD, mind.stance());
    }

    private void shine() {
        luck = 0;
        mind = new KnightMind(T, () -> luck, now);
        think(sees(4, 0));
        assertEquals(Stance.SHINING, mind.stance());
    }

    @Test
    void aGuardStopsWhatComesFromTheFrontAndCostsPosture() {
        raise();
        assertEquals(BlowResult.BLOCKED, mind.answer(hit(BlowKind.COMBO, 0, 3), now + 3).result());
        assertEquals(0.92f, mind.posture(), 1e-4);
        assertEquals(BlowResult.LANDS,
                mind.answer(new Hit(BlowKind.COMBO, WeaponKind.NORMAL, 0, false, 3), now + 3).result());
        assertEquals(0.92f, mind.posture(), 1e-4);
    }

    @Test
    void whatEachThingCosts() {
        for (Object[] row : new Object[][] {{BlowKind.COMBO, WeaponKind.NORMAL, 2, 12f}, {BlowKind.COMBO, WeaponKind.LIGHT, 0, 4f},
                {BlowKind.COMBO, WeaponKind.HEAVY, 0, 10f}, {BlowKind.CRITICAL, WeaponKind.NORMAL, 0, 60f},
                {BlowKind.REPULSION, WeaponKind.NORMAL, 0, 20f}, {BlowKind.BOLT, WeaponKind.NORMAL, 0, 10f},
                {BlowKind.CHARGED_BOLT, WeaponKind.NORMAL, 0, 25f}, {BlowKind.CONVERGENCE, WeaponKind.NORMAL, 0, 100f}}) {
            mind = new KnightMind(T, () -> luck, now);
            raise();
            mind.answer(new Hit((BlowKind) row[0], (WeaponKind) row[1], (int) row[2], true, 4), now);
            assertEquals(1 - (float) row[3] / 100, mind.posture(), 1e-4, row[0].toString() + row[1]);
        }
    }

    @Test
    void daggersAreQuickerThanItsEyes() {
        raise();
        assertEquals(BlowResult.LANDS, mind.answer(new Hit(BlowKind.COMBO, WeaponKind.LIGHT, 0, true, 2), now + 2).result());
        assertEquals(BlowResult.BLOCKED, mind.answer(new Hit(BlowKind.COMBO, WeaponKind.LIGHT, 1, true, 2), now + 8).result());
    }

    @Test
    void aCriticalGoesThroughTheGuardAndConvergenceInPart() {
        raise();
        assertEquals(BlowResult.LANDS, mind.answer(hit(BlowKind.CRITICAL, 0, 4), now).result());
        mind = new KnightMind(T, () -> luck, now);
        raise();
        Answer convergence = mind.answer(hit(BlowKind.CONVERGENCE, 0, 0), now);
        assertEquals(1 / 3f, convergence.through(), 1e-4);
        assertEquals(60, convergence.stagger());
        assertEquals(Stance.BROKEN, mind.stance());
    }

    @Test
    void theShiningGuardParriesOnlyWhatBeginsOnceItHasShoneForAWhile() {
        shine();
        assertFalse(mind.turnsBack(now + 6));
        assertTrue(mind.turnsBack(now + 7));
        // Started at the fourth tick of the light: nobody could have held it back.
        assertEquals(BlowResult.BLOCKED, mind.answer(hit(BlowKind.COMBO, 0, 5), now + 9).result());
        shine();
        assertEquals(BlowResult.PARRIED, mind.answer(hit(BlowKind.COMBO, 0, 3), now + 10).result());
        assertEquals(1, mind.posture());
        now += 10;
        Plan plan = think(sees(2, 0));
        assertEquals(KnightBlows.REPLY, plan.attack().blows().getFirst().id());
        assertTrue(plan.attack().blows().getFirst().parryable());
    }

    @Test
    void threeStoppedInARowAreAnsweredWithABlow() {
        raise();
        for (int i = 0; i < 3; i++) mind.answer(hit(BlowKind.COMBO, i, 3), now += 4);
        assertNotNull(think(sees(2, 0)).attack());
    }

    @Test
    void fourParriesInARowOrTwoWithTheirCriticalsBreakIt() {
        assertEquals(0, mind.parried(now));
        assertEquals(0, mind.parried(now + 40));
        assertEquals(60, mind.parried(now + 80));
        mind = new KnightMind(T, () -> luck, now);
        mind.parried(now);
        mind.answer(hit(BlowKind.CRITICAL, 0, 7), now + 15);
        assertEquals(60, mind.parried(now + 60));
        assertEquals(1, new KnightMind(T, () -> luck, now).posture());
    }

    @Test
    void whoeverEatsNearItIsStruckOnceInAWhile() {
        Senses eating = new Senses(3.5, true, true, 0, 0, 3.3, true, false, false, false, true);
        Plan plan = think(eating);
        assertEquals(KnightBlows.JAB, plan.attack().blows().getFirst().id());
        mind.began(plan.attack(), now);
        mind.ended(false, now);
        assertNull(think(eating).attack());
    }

    @Test
    void waitsForFarnessToFall() {
        Senses shielded = new Senses(2, true, true, 0, 0, 3.3, true, false, true, false, true);
        for (int i = 0; i < 200; i++) assertNull(think(shielded).attack());
    }

    /** One strong blow out of four is red, and never two in a row. */
    @Test
    void theRedOnesAreAQuarterAndNeverFollowEachOther() {
        SplittableRandom random = new SplittableRandom(5);
        mind = new KnightMind(T, () -> (float) random.nextDouble(), now);
        int red = 0;
        int green = 0;
        boolean last = false;
        while (red + green < 4000) {
            Attack attack = think(sees(2, 0)).attack();
            if (attack == null) continue;
            mind.began(attack, now);
            mind.ended(false, now += attack.blows().getFirst().length());
            BlowPower power = attack.blows().getFirst().power();
            if (power == BlowPower.NORMAL) continue;
            boolean isRed = power == BlowPower.UNSTOPPABLE;
            assertFalse(isRed && last);
            last = isRed;
            if (isRed) red++; else green++;
        }
        assertEquals(0.25, red / (double) (red + green), 0.03);
    }

    @Test
    void canBeTaughtMore() {
        Attack fan = Attack.of(ArcanistBlows.spell("fan", 20, 20));
        mind.learn(new Trick("fan", fan, 0, 8, 100, 100), now);
        boolean used = false;
        for (int i = 0; i < 120 && !used; i++) {
            Attack attack = think(sees(2, 0)).attack();
            used = attack == fan;
            if (attack != null && !used) {
                mind.began(attack, now);
                mind.ended(false, now);
            }
        }
        assertTrue(used);
        mind.began(fan, now);
        mind.forget("fan");
        for (int i = 0; i < 300; i++) assertTrue(think(sees(2, 0)).attack() != fan);
    }

    @Test
    void aPerfectParryCostsItAFifthMore() {
        mind.parried(now, Parry.NORMAL);
        assertEquals(0.65f, mind.posture(), 1e-4);
        mind.parried(now, Parry.PERFECT);
        assertEquals(0.23f, mind.posture(), 1e-4);
    }

    /** Two of each break it with a hundred of posture; one parry and its critical take 50. */
    @Test
    void theCriticalThatAParryOpensCostsItHalf() {
        mind.parried(now, Parry.NORMAL);
        mind.endure(now + 1, sees(2, 0), true);
        mind.answer(hit(BlowKind.CRITICAL, 0, 6), now + 7);
        assertEquals(0.50f, mind.posture(), 1e-4);
        mind.answer(hit(BlowKind.CRITICAL, 0, 6), now + 23);
        assertEquals(0.20f, mind.posture(), 1e-4, "only the first one");
    }

    /** Like the Master of the arena, that rests after each opening. */
    @Test
    void norDoesOneThatDecidesByItselfRemember() {
        mind = new KnightMind(T, () -> luck, now) {
            @Override
            protected Plan decide(long at, Senses s) { return Plan.walk(Plan.Feet.STAND, 0, 0); }
        };
        mind.parried(now, Parry.NORMAL);
        mind.endure(++now, sees(3, 0), true);
        think(sees(3, 0));
        float before = mind.posture();
        mind.answer(hit(BlowKind.CRITICAL, 0, 6), now);
        assertEquals(0.30f, before - mind.posture(), 1e-4);
    }

    @Test
    void onceItIsBackOnItsFeetTheParryIsForgotten() {
        mind.parried(now, Parry.NORMAL);
        now += 30;
        luck = 0.99f;
        think(sees(4, 0));
        mind.answer(hit(BlowKind.CRITICAL, 0, 6), now);
        assertEquals(0.35f, mind.posture(), 1e-4);
    }

    @Test
    void withoutTheNewCoreTheCriticalCostsWhatItAlwaysDid() {
        mind.parried(now);
        mind.answer(hit(BlowKind.CRITICAL, 0, 6), now + 7);
        assertEquals(0.35f, mind.posture(), 1e-4);
    }

    @Test
    void aStepAsideAtTheLastMomentTakesPostureAndMayBreakIt() {
        for (int i = 0; i < 3; i++) assertEquals(0, mind.stepped(now, 25));
        assertEquals(0.25f, mind.posture(), 1e-4);
        assertEquals(60, mind.stepped(now, 25));
    }

    @Test
    void itsSecondSlashIsHighEnoughToRollUnderOnlyWhenItsNumbersSaySo() {
        BlowShape.Spot low = new BlowShape.Spot(2, 0, 0, 0.6, 0.3);
        BlowShape.Spot crouched = new BlowShape.Spot(2, 0, 0, 1.5, 0.3);
        for (int i = 0; i < 3; i++) {
            BlowShape today = KnightBlows.chain(T, 3).blows().get(i).shape();
            assertTrue(today.catches(low, 1.95));
            BlowShape high = KnightBlows.chain(T.withNewCore(), 3).blows().get(i).shape();
            assertEquals(i != 1, high.catches(low, 1.95), "slash " + i);
            assertTrue(high.catches(crouched, 1.95));
            assertEquals(today, high.above(0));
        }
    }

    // With the new core.

    private void renewed() {
        luck = 0.9f;
        mind = new KnightMind(T.withNewCore(), () -> luck, now);
    }

    @Test
    void theNumbersOfTheNewCore() {
        KnightTuning n = T.withNewCore();
        assertEquals(List.of(2.5, 1.6, 1.6), KnightBlows.chain(n, 3).blows().stream().map(b -> b.advance()).toList());
        assertTrue(KnightBlows.chain(n, 3).blows().stream().allMatch(b -> b.lock() == 1));
        assertEquals(4, KnightBlows.thrust(n).blows().getFirst().lock(), "A step aside is still enough for the red one");
        assertEquals(12, KnightBlows.chain(n, 3).blows().getLast().recovery());
        assertEquals(T.slashes().firstWindup(), n.slashes().firstWindup());
        assertEquals(T.slashes().nextWindup(), n.slashes().nextWindup());
    }

    @Test
    void aRestOfYourOwnStays() {
        KnightTuning.Slashes s = T.slashes();
        KnightTuning own = T.withSlashes(new KnightTuning.Slashes(s.reach(), s.lunge(), s.step(), s.damage(), s.firstWindup(),
                s.nextWindup(), 20, s.longest(), s.pauseMin(), s.pauseMax()));
        assertEquals(20, own.withNewCore().slashes().recovery());
    }

    @Test
    void itRunsAtWhoeverThrowsSpellsFromAfar() {
        renewed();
        think(sees(9, 0));
        mind.answer(hit(BlowKind.CHARGED_BOLT, 0, 0), now);
        assertEquals(Plan.Feet.CHASE, think(sees(9, 0)).feet());
        now += 199;
        assertFalse(think(sees(9, 0)).feet() == Plan.Feet.CHASE);
    }

    /** From its ring it would only step out of reach of somebody who goes on running. */
    @Test
    void andStrikesNearerThem() {
        renewed();
        think(sees(9, 0));
        mind.answer(hit(BlowKind.BOLT, 0, 0), now);
        now += 60;
        assertNull(think(sees(3, 0)).attack());
        assertNotNull(think(sees(1.8, 0)).attack());
    }

    @Test
    void notAtWhoeverDoesItClose() {
        renewed();
        think(sees(4, 0));
        mind.answer(hit(BlowKind.BOLT, 0, 0), now);
        assertFalse(think(sees(9, 0)).feet() == Plan.Feet.CHASE);
    }

    @Test
    void norWithTheRulesOfToday() {
        think(sees(9, 0));
        mind.answer(hit(BlowKind.BOLT, 0, 0), now);
        assertFalse(think(sees(9, 0)).feet() == Plan.Feet.CHASE);
    }
}
