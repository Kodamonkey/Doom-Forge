package dev.doomforge.deep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.Attack;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class VhalMindTest {
    private final VhalMind mind = new VhalMind(new VhalBlows(1), new Random(3));

    private static VhalMind.Sight at(double distance) { return new VhalMind.Sight(distance, false, false, true, true, -1, false, false); }

    private VhalMind.Order next(VhalPhase phase, VhalMind.Sight sight, int most) {
        for (int i = 0; i < most; i++) {
            VhalMind.Order order = mind.think(phase, sight);
            if (order.attack() != null) return order;
        }
        return null;
    }

    private Set<VhalMind.Move> seen(VhalPhase phase, double... distances) {
        Set<VhalMind.Move> seen = EnumSet.noneOf(VhalMind.Move.class);
        for (int i = 0; i < 300; i++) {
            VhalMind.Order order = next(phase, at(distances[i % distances.length]), 400);
            if (order == null) continue;
            seen.add(order.move());
            mind.onAttackOver(phase, false);
        }
        return seen;
    }

    @Test
    void eachPhaseHasItsOwnBlows() {
        assertEquals(EnumSet.of(VhalMind.Move.ANVIL, VhalMind.Move.SWEEP, VhalMind.Move.SLAG, VhalMind.Move.CHARGE),
                seen(VhalPhase.HAMMER, 3, 9));
        assertEquals(EnumSet.of(VhalMind.Move.CHAIN, VhalMind.Move.STEP, VhalMind.Move.THRUST),
                seen(VhalPhase.LAST_BLADE, 3, 9));
    }

    @Test
    void nobodyIsSafeByStayingAway() {
        for (VhalPhase phase : new VhalPhase[] {VhalPhase.HAMMER, VhalPhase.LIT_FORGE}) {
            mind.reset();
            assertNotNull(next(phase, at(20), 60));
        }
        // With the blade he comes after them instead.
        assertEquals(VhalMind.Walk.CLOSE_IN, mind.think(VhalPhase.LAST_BLADE, at(20)).walk());
    }

    @Test
    void neverTheSameChainTwiceInARow() {
        Attack last = null;
        for (int i = 0; i < 100; i++) {
            VhalMind.Order order = next(VhalPhase.LAST_BLADE, at(1.5), 400);
            if (order.move() != VhalMind.Move.CHAIN) continue;
            if (last != null) assertTrue(last.blows().size() != order.attack().blows().size()
                    || !last.blows().equals(order.attack().blows()));
            last = order.attack();
            mind.onAttackOver(VhalPhase.LAST_BLADE, false);
        }
    }

    /** His clock stands still while he strikes: the length of a chain is not to be waited for again after it. */
    @Test
    void afterEachChainHeWaitsOnlyForThePauseHeTakes() {
        next(VhalPhase.LAST_BLADE, at(1.5), 400);
        for (int i = 0; i < 200; i++) {
            mind.onAttackOver(VhalPhase.LAST_BLADE, false);
            int waited = 1;
            while (mind.think(VhalPhase.LAST_BLADE, at(1.5)).attack() == null) waited++;
            assertTrue(waited >= 8 && waited <= 24, "waited " + waited);
        }
    }

    @Test
    void whoeverDrinksInHisFaceIsShoved() {
        VhalMind.Order order = next(VhalPhase.HAMMER, new VhalMind.Sight(3, false, true, true, true, -1, false, false), 5);
        assertEquals(VhalMind.Move.SHOVE, order.move());
    }

    @Test
    void theJudgementComesAsSoonAsItIsDue() {
        VhalMind.Order order = mind.think(VhalPhase.LAST_BLADE, new VhalMind.Sight(18, false, false, true, true, -1, true, false));
        assertEquals(VhalMind.Move.JUDGEMENT, order.move());
    }

    @Test
    void nothingIsStartedThatWouldLandWhileTheFloorBursts() {
        Random dice = new Random(9);
        for (int i = 0; i < 20000; i++) {
            int fire = dice.nextInt(41);
            VhalMind.Order order = mind.think(VhalPhase.LIT_FORGE,
                    new VhalMind.Sight(dice.nextDouble() * 14, false, false, true, true, fire, false, false));
            if (order.attack() == null) continue;
            int first = order.attack().firstImpact(), last = order.attack().lastImpact();
            assertTrue(last + VhalMind.FIRE_CLEARANCE <= fire || first - VhalMind.FIRE_CLEARANCE >= fire);
            mind.onAttackOver(VhalPhase.LIT_FORGE, false);
        }
    }

    @Test
    void guardsSometimesAndAnswersAfterThreeStops() {
        boolean guarded = false;
        VhalMind.Sight calm = at(3), swing = new VhalMind.Sight(3, true, false, true, true, -1, false, false);
        for (int i = 0; i < 4000 && !guarded; i++) {
            VhalMind.Order order = mind.think(VhalPhase.LAST_BLADE, i % 20 < 8 ? swing : calm);
            if (order.attack() != null) mind.onAttackOver(VhalPhase.LAST_BLADE, false);
            guarded = order.guard();
        }
        assertTrue(guarded);
        for (int i = 0; i < 3; i++) mind.onGuarded();
        assertTrue(!mind.guarding());
        assertNotNull(next(VhalPhase.LAST_BLADE, calm, 3));
    }

    @Test
    void neverRunsIntoHisOwnAnvil() {
        for (VhalPhase phase : VhalPhase.values()) {
            Set<VhalMind.Move> seen = EnumSet.noneOf(VhalMind.Move.class);
            Random dice = new Random(3);
            for (int i = 0; i < 20000; i++) {
                VhalMind.Order order = mind.think(phase, new VhalMind.Sight(1 + dice.nextDouble() * 12, false, false, true, true, -1, false, true));
                if (order.attack() == null) continue;
                assertTrue(order.attack().blows().stream().noneMatch(b -> b.lunge().charges()), order.move().toString());
                seen.add(order.move());
                mind.onAttackOver(phase, false);
            }
            assertFalse(seen.isEmpty(), "and he still fights in " + phase);
        }
    }

    @Test
    void doesNothingWhileHeIsNotFree() {
        VhalMind.Order order = mind.think(VhalPhase.HAMMER, new VhalMind.Sight(2, false, false, true, false, -1, false, false));
        assertEquals(VhalMind.Walk.STAND, order.walk());
    }
}
