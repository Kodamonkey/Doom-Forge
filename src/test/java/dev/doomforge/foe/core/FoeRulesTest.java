package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FoeRulesTest {
    @Test
    void aZombieReachesAsMinecraftSays() {
        assertEquals(1.43, FoeRules.reach(0.6, 0), 1e-9);
        assertEquals(2.23, FoeRules.reach(0.6, 0) + FoeKind.ZOMBIE.advance(), 1e-9);
    }

    @Test
    void onlyWeakOnesHitHarder() {
        assertEquals(1.5f, FoeRules.damageFactor(true, 3, 1.5, 8), 1e-6);
        assertEquals(8f / 6, FoeRules.damageFactor(true, 6, 1.5, 8), 1e-6);
        assertEquals(1f, FoeRules.damageFactor(true, 7, 1.5, 8), 1e-6);
        assertEquals(1f, FoeRules.damageFactor(false, 3, 1.5, 8), 1e-6);
    }

    @Test
    void slowOnesApproachFasterUpToALimit() {
        assertEquals(1.4, FoeRules.approach(0.23, 1, 1.4, 0.33), 1e-9);
        assertEquals(0.33 / 0.25, FoeRules.approach(0.25, 1, 1.4, 0.33), 1e-9);
        assertEquals(1, FoeRules.approach(0.4, 1, 1.4, 0.33), 1e-9);
    }

    @Test
    void steadyOnlyNearAndWithTheTurn() {
        assertTrue(FoeRules.steady(true, 3.5));
        assertFalse(FoeRules.steady(true, 3.6));
        assertFalse(FoeRules.steady(false, 1));
    }

    @Test
    void spidersJumpFromTwoToFourBlocks() {
        assertFalse(FoeRules.leaps(1.9));
        assertTrue(FoeRules.leaps(2) && FoeRules.leaps(4));
        assertFalse(FoeRules.leaps(4.1));
    }

    @Test
    void theNearOnesCircleAndTheOthersKeepBack() {
        assertEquals(0, RingRule.step(4.5, 0, 1).forward(), 1e-6);
        assertTrue(RingRule.step(4.5, 0, 1).around() > 0);
        assertTrue(RingRule.step(4.5, 0, -1).around() < 0);
        assertTrue(RingRule.step(3, 5, 1).forward() < 0);
        assertTrue(RingRule.step(5.4, 5, 1).forward() > 0);
        assertTrue(RingRule.step(6, 6, 1).forward() < 0);
        assertEquals(RingRule.Step.STAY, RingRule.step(8, 6, 1));
        assertTrue(RingRule.outer(6) > RingRule.outer(5));
    }

    @Test
    void anArrowWaitsForABlowButNotForever() {
        assertEquals(14, ArrowRule.warnAfter());
        assertEquals(116, ArrowRule.arrival(100, 16));
        assertTrue(ArrowRule.holds(false, 19));
        assertFalse(ArrowRule.holds(false, 20));
        assertFalse(ArrowRule.holds(true, 0));
    }

    @Test
    void everyKindHasAnAttackWithItsTimes() {
        for (FoeKind kind : FoeKind.values()) {
            Attack attack = kind.attack(kind.windup(), kind.recovery(), 1.5);
            assertEquals(kind.windup(), attack.firstImpact(), kind.name());
            assertEquals(kind.recovery(), attack.blows().getLast().recovery(), kind.name());
        }
    }

    /** Whoever stands one block lower has their head under it. */
    @Test
    void aHighSweepPassesOverWhoeverIsABlockLower() {
        assertTrue(FoeRules.sweepMeets(1));
        assertTrue(FoeRules.sweepMeets(0));
        assertTrue(FoeRules.sweepMeets(-0.5));
        assertFalse(FoeRules.sweepMeets(-1));
    }
}
