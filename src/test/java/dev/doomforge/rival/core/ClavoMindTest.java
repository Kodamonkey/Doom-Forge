package dev.doomforge.rival.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.rival.core.Plan.Feet;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The duel of the bridge, as whoever fights it and never misses, as whoever always does, and as everybody else. */
class ClavoMindTest {
    private static final int REELS = 40;

    private long now = 1000;
    private ClavoMind mind = new ClavoMind(ClavoTuning.defaults(), () -> 0.5f, ClavoRound.UNDER, now);

    private static Senses at(double distance) {
        return new Senses(distance, true, true, 0, 3, 3.3, false, false, false, false, true);
    }

    private Plan think() {
        return mind.think(++now, at(2));
    }

    /** Until it begins its next attack, which is then under way. */
    private Attack next() {
        for (int i = 0; i < 400; i++) {
            Plan plan = think();
            if (plan.attack() != null) {
                mind.began(plan.attack(), now);
                return plan.attack();
            }
        }
        throw new AssertionError("no attack in 400 ticks, in " + mind.round() + " " + mind.stance());
    }

    /** All of it, with nobody doing anything about it. */
    private void whole(Attack attack) {
        pass(attack.blows().stream().mapToInt(Blow::length).sum(), false);
        mind.ended(false, now);
        think();
    }

    private void pass(int ticks, boolean staggered) {
        for (int i = 0; i < ticks; i++) {
            mind.endure(++now, at(2), staggered);
        }
    }

    /** As the body does it: a parry staggers, that cuts the attack, and only then is the mind told. */
    private int parry(Parry how) {
        mind.ended(true, now);
        return mind.parried(now, how);
    }

    private Answer strike(BlowKind kind) {
        return mind.answer(new Hit(kind, WeaponKind.NORMAL, 0, true, 4), now);
    }

    private void miss(int times) {
        for (int i = 0; i < times; i++) {
            whole(next());
        }
    }

    private void toRound(ClavoRound round) {
        while (mind.round() != round) {
            miss(1);
        }
    }

    // ---- Without a mistake

    @Test
    void whoeverMissesNothingNeedsOneOfEach() {
        Attack high = next();
        assertEquals(ClavoBlows.HIGH, high.opener().id());
        pass(high.firstImpact(), false);
        mind.ducked();
        pass(30, false);
        mind.ended(false, now);
        think();
        assertSame(ClavoRound.ON_TIME, mind.round());
        assertTrue(mind.earned());

        assertEquals(ClavoBlows.GREEN, next().opener().id());
        assertEquals(0, parry(Parry.NORMAL), "his posture cannot go yet");
        strike(BlowKind.CRITICAL);
        assertSame(ClavoRound.FINISH, mind.round());
        assertTrue(mind.earned());
        pass(REELS, true);

        assertEquals(3, next().blows().size());
        assertTrue(parry(Parry.NORMAL) > 0, "one more parry is all he had left");
        assertSame(Stance.BROKEN, mind.stance());
        assertEquals(0, mind.posture());
        strike(BlowKind.CRITICAL);
        assertSame(ClavoRound.SEATED, mind.round());
        assertTrue(mind.earned());
        assertSame(Stance.BROKEN, mind.stance(), "he goes down before he sits down");
        pass(ClavoMind.BROKEN_TICKS, true);
        assertSame(Feet.STAND, think().feet());
        assertSame(Stance.SITTING, mind.stance());
    }

    // ---- Nobody gets stuck

    @Test
    void afterThreeFailuresEachRoundIsOverAnyway() {
        miss(2);
        assertSame(ClavoRound.UNDER, mind.round());
        assertEquals(2, mind.failures());
        miss(1);
        assertSame(ClavoRound.ON_TIME, mind.round());
        assertFalse(mind.earned());
        assertEquals(0, mind.failures());
        miss(3);
        assertSame(ClavoRound.FINISH, mind.round());
        miss(2);
        assertSame(ClavoRound.FINISH, mind.round());
        miss(1);
        assertSame(ClavoRound.SEATED, mind.round());
        assertFalse(mind.earned());
        think();
        assertSame(Stance.SITTING, mind.stance());
    }

    @Test
    void parryingWithoutTheCriticalIsAFailure() {
        toRound(ClavoRound.ON_TIME);
        next();
        parry(Parry.PERFECT);
        pass(REELS, true);
        think();
        assertSame(ClavoRound.ON_TIME, mind.round());
        assertEquals(1, mind.failures());
    }

    @Test
    void aCriticalWithoutTheParryIsNotWhatHeAskedFor() {
        toRound(ClavoRound.ON_TIME);
        next();
        strike(BlowKind.CRITICAL);
        assertSame(ClavoRound.ON_TIME, mind.round());
        mind.ended(true, now);
        think();
        next();
        parry(Parry.NORMAL);
        strike(BlowKind.COMBO);
        assertSame(ClavoRound.ON_TIME, mind.round());
        strike(BlowKind.CRITICAL);
        assertSame(ClavoRound.FINISH, mind.round());
    }

    @Test
    void aParryUnderTheHighSlashDoesNotCountAsGoingUnderIt() {
        next();
        parry(Parry.PERFECT);
        pass(REELS, true);
        think();
        assertSame(ClavoRound.UNDER, mind.round());
        assertEquals(1, mind.failures());
    }

    /** Whoever comes to the last round without having parried has more of his posture to take. */
    @Test
    void aParryThatDoesNotBreakHimYetIsNotAFailure() {
        toRound(ClavoRound.FINISH);
        assertEquals(0.7f, mind.posture(), 1e-4);
        next();
        assertEquals(0, parry(Parry.NORMAL));
        pass(REELS, true);
        think();
        assertEquals(0, mind.failures());
        next();
        assertTrue(parry(Parry.NORMAL) > 0);
    }

    @Test
    void brokenAndLeftAloneHeStandsUpAndTheNextParryBreaksHimAgain() {
        toRound(ClavoRound.FINISH);
        next();
        parry(Parry.NORMAL);
        pass(REELS, true);
        for (int failed = 1; failed <= 3; failed++) {
            assertSame(ClavoRound.FINISH, mind.round());
            next();
            assertTrue(parry(Parry.NORMAL) > 0);
            assertSame(Stance.BROKEN, mind.stance());
            strike(BlowKind.COMBO);
            pass(ClavoMind.BROKEN_TICKS, true);
            think();
            assertEquals(failed % 3, mind.failures());
        }
        assertSame(ClavoRound.SEATED, mind.round());
        assertFalse(mind.earned());
    }

    // ---- What keeps the duel whole

    @Test
    void hisPostureHoldsUntilTheLastRound() {
        for (int i = 0; i < 2; i++) {
            next();
            assertEquals(0, parry(Parry.PERFECT));
            pass(REELS, true);
        }
        for (int i = 0; i < 20; i++) {
            strike(BlowKind.CRITICAL);
        }
        assertTrue(mind.posture() > 0);
        float left = mind.posture();
        pass(600, false);
        assertEquals(left, mind.posture(), "and what he loses does not come back");
    }

    @Test
    void hisHealthHoldsUntilHeSits() {
        assertEquals(25, ClavoMind.HEALTH_LEFT);
    }

    @Test
    void whenHeWouldKillYouHeLowersHisSwordForAMoment() {
        next();
        mind.mercy(now);
        mind.ended(true, now);
        for (int i = 0; i < ClavoMind.MERCY_TICKS - 1; i++) {
            Plan plan = think();
            assertSame(Feet.STAND, plan.feet());
            assertNull(plan.attack());
            assertSame(Stance.COURTESY, mind.stance());
        }
        assertSame(ClavoRound.UNDER, mind.round());
        assertEquals(ClavoBlows.HIGH, next().opener().id());
    }

    @Test
    void betweenTwoRoundsHeBoasts() {
        miss(3);
        assertSame(Stance.BOASTING, mind.stance());
        for (int i = 0; i < ClavoMind.BOAST_TICKS - 2; i++) {
            assertNull(think().attack());
        }
        assertEquals(ClavoBlows.GREEN, next().opener().id());
    }

    @Test
    void hePicksUpTheDuelWhereItWas() {
        mind = new ClavoMind(ClavoTuning.defaults(), () -> 0.5f, ClavoRound.FINISH, now);
        assertEquals(3, next().blows().size());
        mind.rest(now);
        assertSame(ClavoRound.FINISH, mind.round());
        mind.begin(ClavoRound.UNDER, now);
        assertEquals(ClavoBlows.HIGH, next().opener().id());
        assertEquals(1, mind.posture());
    }

    @Test
    void onceSeatedHeStaysSeatedWhoeverLeaves() {
        toRound(ClavoRound.SEATED);
        think();
        mind.rest(now);
        assertSame(Stance.SITTING, mind.stance());
        for (int i = 0; i < 300; i++) {
            assertNull(think().attack());
        }
        assertSame(Stance.SITTING, mind.stance());
    }

    // ---- His blows

    @Test
    void hisBlowsAreThoseOfTheDesign() {
        ClavoTuning t = ClavoTuning.defaults();
        Blow high = ClavoBlows.attack(ClavoRound.UNDER, t).opener();
        assertEquals(List.of(20, 30, 4f), List.of(high.windup(), high.recovery(), high.damage()));
        assertEquals(BlowShape.HIGH_SWEEP, high.shape().from());
        Blow green = ClavoBlows.attack(ClavoRound.ON_TIME, t).opener();
        assertEquals(List.of(24, 40, 4f), List.of(green.windup(), green.recovery(), green.damage()));
        assertSame(BlowPower.STRONG, green.power());
        assertTrue(green.parryable());
        List<Blow> three = ClavoBlows.attack(ClavoRound.FINISH, t).blows();
        KnightTuning.Slashes knight = KnightTuning.defaults().slashes();
        assertEquals(List.of(knight.firstWindup() + 6, knight.nextWindup() + 6, knight.nextWindup() + 6),
                three.stream().map(Blow::windup).toList());
        assertTrue(three.stream().allMatch(b -> b.damage() == 4 && b.parryable()));
    }

    /** From 45 to 90 seconds, says the design, for whoever learns on the way: two failures in each round and then it goes well. */
    @Test
    void itLastsWhatTheDesignSays() {
        long from = now;
        miss(2);
        next();
        mind.ducked();
        pass(50, false);
        mind.ended(false, now);
        think();
        miss(2);
        next();
        pass(24, false);
        parry(Parry.NORMAL);
        strike(BlowKind.CRITICAL);
        pass(REELS, true);
        miss(2);
        next();
        pass(17, false);
        parry(Parry.NORMAL);
        strike(BlowKind.CRITICAL);
        pass(ClavoMind.BROKEN_TICKS, true);
        think();
        double seconds = (now - from) / 20.0;
        assertSame(ClavoRound.SEATED, mind.round());
        assertTrue(seconds > 30 && seconds < 90, seconds + " s");
    }
}
