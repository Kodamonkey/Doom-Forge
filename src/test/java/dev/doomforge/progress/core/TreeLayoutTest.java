package dev.doomforge.progress.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.progress.core.TreeLayout.Spot;
import dev.doomforge.progress.core.TreeLayout.Way;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TreeLayoutTest {
    /** Two rhombuses of 33 pixels whose points only touch: how far apart, adding both axes. */
    private static final double TOUCHING = 31.5;

    @Test
    void noNodeCoversAnotherInTheSmallestWindow() {
        List<Ability> all = List.of(Ability.values());
        for (Ability a : all) {
            for (Ability b : all.subList(a.ordinal() + 1, all.size())) {
                Spot p = TreeLayout.spot(a);
                Spot q = TreeLayout.spot(b);
                double apart = Math.abs(p.x() - q.x()) * TreeLayout.TIGHTEST_X + Math.abs(p.y() - q.y()) * TreeLayout.TIGHTEST_Y;
                assertTrue(apart >= TOUCHING, a + " and " + b + ": " + apart);
            }
        }
    }

    @Test
    void everythingIsInsideTheEdges() {
        for (Ability a : Ability.values()) {
            Spot s = TreeLayout.spot(a);
            assertTrue(s.x() - 20 >= TreeLayout.LEFT && s.x() + 20 <= TreeLayout.RIGHT, a.name());
            assertTrue(s.y() - 20 >= TreeLayout.TOP && s.y() + 20 <= TreeLayout.BOTTOM, a.name());
        }
    }

    /** From the four that the arrows choose first. */
    @Test
    void theArrowsReachEverything() {
        Set<Ability> seen = EnumSet.of(Ability.DOUBLE_JUMP, Ability.BOLT, Ability.FIRM_GUARD, Ability.DEEP_FLASK);
        Deque<Ability> left = new ArrayDeque<>(seen);
        while (!left.isEmpty()) {
            Ability from = left.remove();
            for (Way way : Way.values()) {
                Ability to = TreeLayout.towards(from, way);
                if (to != null && seen.add(to)) left.add(to);
            }
        }
        assertEquals(EnumSet.allOf(Ability.class), seen);
    }

    @Test
    void theArrowsClimbTheNewBranch() {
        assertEquals(Ability.DOUBLE_EDGE, TreeLayout.towards(Ability.FIRM_GUARD, Way.LEFT));
        assertEquals(Ability.DOUBLE_EDGE, TreeLayout.towards(Ability.DOUBLE_JUMP, Way.UP));
        assertEquals(Ability.WIND_BLADE, TreeLayout.towards(Ability.DOUBLE_EDGE, Way.UP));
        assertEquals(Ability.STEEL_CROSS, TreeLayout.towards(Ability.WIND_BLADE, Way.LEFT));
        assertEquals(Ability.COUNTER_EDGE, TreeLayout.towards(Ability.STEEL_CROSS, Way.UP));
        assertEquals(Ability.EDGE_STORM, TreeLayout.towards(Ability.COUNTER_EDGE, Way.LEFT));
        assertEquals(Ability.PLUNGE, TreeLayout.towards(Ability.FIRM_GUARD, Way.UP), "the sword's as always");
    }
}
