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
    void threeEmbersAreLeftOverAfterTheWholeTree() {
        assertEquals(36, AbilityTree.cost(List.of(Ability.values())));
        int all = 0;
        for (EmberSource s : EmberSource.values()) {
            all += s.embers() * s.times();
        }
        assertEquals(39, all);
    }

    @Test
    void theNewBranchIsOneChainFromTheCentre() {
        List<Ability> twins = AbilityTree.nodes().stream().filter(n -> n.branch() == AbilityTree.Branch.TWIN_BLADES)
                .map(AbilityTree.Node::ability).toList();
        assertEquals(List.of(Ability.DOUBLE_EDGE, Ability.WIND_BLADE, Ability.STEEL_CROSS, Ability.COUNTER_EDGE, Ability.EDGE_STORM), twins);
        assertEquals(9, AbilityTree.cost(twins));
        ProgressState state = new ProgressState();
        for (int i = 0; i < 6; i++) {
            state.award(EmberSource.FORGE);
        }
        assertEquals(Purchase.LOCKED, state.learn(Ability.WIND_BLADE));
        assertEquals(Purchase.OK, state.learn(Ability.DOUBLE_EDGE), "with the first ember of all");
        assertEquals(Purchase.OK, state.learn(Ability.WIND_BLADE));
        assertEquals(Purchase.OK, state.learn(Ability.STEEL_CROSS));
        assertEquals(Purchase.OK, state.learn(Ability.COUNTER_EDGE));
        assertEquals(Purchase.POOR, state.learn(Ability.EDGE_STORM));
    }

    /** They travel by position and are saved by name: what was there keeps both. */
    @Test
    void whatIsNewGoesAtTheEnd() {
        assertEquals(16, Ability.DEEP_FLASK.ordinal());
        assertEquals(17, Ability.DOUBLE_EDGE.ordinal());
        assertEquals(6, EmberSource.GORM.ordinal());
        assertEquals(7, EmberSource.VHAL.ordinal());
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

    @Test
    void oneIsTriedWithAllThatItGrowsFrom() {
        assertEquals(Set.of(Ability.WALL_JUMP, Ability.AIR_DASH, Ability.DOUBLE_JUMP), AbilityTree.withWhatItNeeds(Ability.WALL_JUMP));
        assertEquals(Set.of(Ability.DOUBLE_JUMP), AbilityTree.withWhatItNeeds(Ability.DOUBLE_JUMP));
    }
}
