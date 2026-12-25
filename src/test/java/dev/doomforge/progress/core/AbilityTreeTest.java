package dev.doomforge.progress.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AbilityTreeTest {
    @Test
    void everyAbilityHasItsPlace() {
        for (Ability a : Ability.values()) {
            assertNotNull(AbilityTree.node(a), a.name());
            assertNotNull(TreeLayout.spot(a), a.name());
        }
    }

    @Test
    void theWholeTreeCostsTwentySevenOfTheThirtyEmbersThereAre() {
        assertEquals(27, AbilityTree.cost(List.of(Ability.values())));
        int all = 0;
        for (EmberSource s : EmberSource.values()) {
            all += s.embers() * s.times();
        }
        assertEquals(30, all);
    }

    @Test
    void everythingGrowsFromTheCentre() {
        for (AbilityTree.Node node : AbilityTree.nodes()) {
            Set<Ability> seen = EnumSet.noneOf(Ability.class);
            AbilityTree.Node at = node;
            while (at.needs() != null) {
                assertTrue(seen.add(at.ability()), "goes round in circles: " + node);
                assertEquals(node.branch(), at.branch());
                at = AbilityTree.node(at.needs());
            }
        }
    }

    @Test
    void saysWhyNot() {
        Set<Ability> known = EnumSet.of(Ability.BOLT);
        assertEquals(Purchase.OWNED, AbilityTree.check(known, 9, Ability.BOLT));
        assertEquals(Purchase.LOCKED, AbilityTree.check(known, 9, Ability.AEGIS));
        assertEquals(Purchase.POOR, AbilityTree.check(known, 0, Ability.REPULSION));
        assertEquals(Purchase.OK, AbilityTree.check(known, 1, Ability.REPULSION));
    }

    @Test
    void noOrderOfPurchasesBreaksADependencyOrOverspends() {
        Random random = new Random(4);
        for (int game = 0; game < 500; game++) {
            ProgressState state = new ProgressState();
            for (int step = 0; step < 120; step++) {
                if (random.nextInt(3) == 0) {
                    state.award(EmberSource.values()[random.nextInt(EmberSource.values().length)]);
                }
                state.learn(Ability.values()[random.nextInt(Ability.values().length)]);
                assertTrue(AbilityTree.cost(state.known()) <= state.earned());
                for (Ability a : state.known()) {
                    Ability needs = AbilityTree.node(a).needs();
                    assertTrue(needs == null || state.knows(needs));
                }
                if (random.nextInt(60) == 0) {
                    state.melt();
                    assertEquals(state.earned(), state.embers());
                }
            }
        }
    }

    @Test
    void allTheEmbersReachForAllTheAbilities() {
        ProgressState state = new ProgressState();
        for (EmberSource s : EmberSource.values()) {
            for (int i = 0; i < s.times(); i++) {
                assertEquals(s.embers(), state.award(s));
            }
            assertEquals(0, state.award(s), "no more from " + s);
        }
        for (Ability a : Ability.values()) {
            assertEquals(Purchase.OK, state.learn(a), a.name());
        }
        assertEquals(3, state.embers());
        assertFalse(state.doorOpen());
    }
}
