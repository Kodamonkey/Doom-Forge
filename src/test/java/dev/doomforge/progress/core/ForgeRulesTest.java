package dev.doomforge.progress.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ForgeRulesTest {
    @Test
    void aWeaponTakesFifteenIngotsToTheTop() {
        int ingots = 0;
        for (int level = 0; level < Tempering.MAX_LEVEL; level++) {
            ingots += Tempering.cost(level);
        }
        assertEquals(15, ingots);
        assertEquals(0.4, Tempering.bonus(5, 0.08), 1e-9);
        assertEquals(0.4, Tempering.bonus(50, 0.08), 1e-9);
        assertEquals(0, Tempering.bonus(-1, 0.08));
    }

    @Test
    void forgeNamesStayAndSeldomRepeat() {
        assertEquals(ForgeName.at(10, 64, -300), ForgeName.at(10, 64, -300));
        Set<ForgeName> names = new HashSet<>();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                ForgeName n = ForgeName.at(x * 352 - 2000, 64 + (x + z) % 9, z * 352 - 2000);
                assertTrue(n.who() >= 0 && n.who() < ForgeName.WORDS && n.how() >= 0 && n.how() < ForgeName.WORDS);
                names.add(n);
            }
        }
        assertTrue(names.size() > 140, "different names: " + names.size());
    }

    @Test
    void holdingFillsAndLettingGoDrains() {
        Hold hold = new Hold(10);
        hold.press();
        for (int i = 0; i < 9; i++) {
            assertFalse(hold.tick());
        }
        assertEquals(0.9f, hold.progress(1), 1e-6);
        hold.release();
        assertFalse(hold.tick());
        assertEquals(0.7f, hold.progress(1), 1e-6);
        hold.press();
        assertFalse(hold.tick());
        assertFalse(hold.tick());
        assertTrue(hold.tick());
        assertFalse(hold.held(), "one press, one purchase");
        assertFalse(hold.tick());
        assertEquals(0f, hold.progress(1));
    }

    @Test
    void theArrowKeysReachEveryAbility() {
        for (Ability start : Ability.values()) {
            Set<Ability> seen = EnumSet.of(start);
            ArrayDeque<Ability> queue = new ArrayDeque<>(seen);
            while (!queue.isEmpty()) {
                Ability at = queue.poll();
                for (TreeLayout.Way way : TreeLayout.Way.values()) {
                    Ability next = TreeLayout.towards(at, way);
                    if (next != null && seen.add(next)) {
                        queue.add(next);
                    }
                }
            }
            assertEquals(EnumSet.allOf(Ability.class), seen, "from " + start);
        }
    }

    @Test
    void noTwoAbilitiesOverlap() {
        for (Ability a : Ability.values()) {
            for (Ability b : Ability.values()) {
                TreeLayout.Spot p = TreeLayout.spot(a);
                TreeLayout.Spot q = TreeLayout.spot(b);
                int apart = Math.abs(p.x() - q.x()) + Math.abs(p.y() - q.y());
                assertTrue(a == b || apart >= 38, a + " " + b + " " + apart);
            }
            TreeLayout.Spot p = TreeLayout.spot(a);
            assertTrue(p.x() - 16 >= TreeLayout.LEFT && p.x() + 16 <= TreeLayout.RIGHT
                    && p.y() - 16 >= TreeLayout.TOP && p.y() + 16 <= TreeLayout.BOTTOM);
        }
    }
}
