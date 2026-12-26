package dev.doomforge.combat.core.twinblades;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.progress.core.Ability;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FormChoiceTest {
    /** Covered, with daggers, every form learnt, rested and with nobody around. */
    private static FormChoice.Facts ready() {
        FormChoice.Facts f = new FormChoice.Facts();
        f.light = true;
        f.covered = true;
        f.known = EnumSet.allOf(Form.class);
        f.stamina = 15;
        return f;
    }

    private static void gives(Form form, FormChoice.Facts f) {
        assertEquals(Optional.of(form), FormChoice.choose(f));
    }

    @Test
    void theStormNeedsTheFullStreakAndSomebodyAtFourBlocks() {
        FormChoice.Facts f = ready();
        f.streakFull = true;
        f.foeAt = 4;
        gives(Form.EDGE_STORM, f);
        f.foeAt = 4.01;
        gives(Form.WIND_BLADE, f);
        f.foeAt = 4;
        f.streakFull = false;
        gives(Form.WIND_BLADE, f);
    }

    @Test
    void theCounterNeedsADefenceOfAMomentAgoAndThatEnemyAtFiveBlocks() {
        FormChoice.Facts f = ready();
        f.sinceDefence = 20;
        f.defendedAt = 5;
        gives(Form.COUNTER_EDGE, f);
        f.sinceDefence = 21;
        gives(Form.WIND_BLADE, f);
        f.sinceDefence = 0;
        f.defendedAt = 5.01;
        gives(Form.WIND_BLADE, f);
    }

    @Test
    void theCrossNeedsSomebodyAtThreeBlocks() {
        FormChoice.Facts f = ready();
        f.foeAt = 3;
        gives(Form.STEEL_CROSS, f);
        f.foeAt = 3.01;
        gives(Form.WIND_BLADE, f);
    }

    @Test
    void theFirstOfTheListWins() {
        FormChoice.Facts f = ready();
        f.streakFull = true;
        f.foeAt = 2;
        f.sinceDefence = 3;
        f.defendedAt = 2;
        gives(Form.COUNTER_EDGE, f);
        f.sinceDefence = 21;
        gives(Form.EDGE_STORM, f);
        f.streakFull = false;
        gives(Form.STEEL_CROSS, f);
    }

    /** A parry fills the streak: with the storm first, whoever knows both would never see the counter. */
    @Test
    void aFreshDefenceGivesTheCounterAndSpentItTheStorm() {
        FormChoice.Facts f = ready();
        f.streakFull = true;
        f.foeAt = 4;
        f.sinceDefence = 0;
        f.defendedAt = 4;
        gives(Form.COUNTER_EDGE, f);
        f.known = EnumSet.of(Form.EDGE_STORM);
        gives(Form.EDGE_STORM, f);
        f.known = EnumSet.allOf(Form.class);
        f.sinceDefence = FormChoice.NEVER;
        gives(Form.EDGE_STORM, f);
    }

    @Test
    void oneNotLearntLeavesItsPlaceToTheNext() {
        FormChoice.Facts f = ready();
        f.streakFull = true;
        f.foeAt = 2;
        f.sinceDefence = 3;
        f.defendedAt = 2;
        f.known = EnumSet.of(Form.STEEL_CROSS, Form.WIND_BLADE);
        gives(Form.STEEL_CROSS, f);
        f.known = EnumSet.of(Form.WIND_BLADE);
        gives(Form.WIND_BLADE, f);
        f.known = Set.of();
        assertEquals(Optional.empty(), FormChoice.choose(f));
    }

    @Test
    void noneWithoutTheGuardOrWithAnotherWeapon() {
        FormChoice.Facts f = ready();
        f.light = false;
        assertEquals(Optional.empty(), FormChoice.choose(f));
        f.light = true;
        f.covered = false;
        assertEquals(Optional.empty(), FormChoice.choose(f));
    }

    @Test
    void whatCannotBePaidForIsStillTheOneChosen() {
        FormChoice.Facts f = ready();
        f.foeAt = 2;
        f.stamina = 3.4f;
        gives(Form.STEEL_CROSS, f);
        assertFalse(FormChoice.pays(Form.STEEL_CROSS, f));
        f.stamina = 3.5f;
        assertTrue(FormChoice.pays(Form.STEEL_CROSS, f));
    }

    @Test
    void theServerGivesALittleRoomAndNoMore() {
        FormChoice.Facts f = ready();
        f.foeAt = 3.4;
        assertTrue(FormChoice.allows(Form.STEEL_CROSS, f, 3, 0.5));
        assertFalse(FormChoice.allows(Form.STEEL_CROSS, f, 3, 0.3));
        f.sinceDefence = 23;
        f.defendedAt = 5.5;
        assertTrue(FormChoice.allows(Form.COUNTER_EDGE, f, 3, 0.5));
        assertFalse(FormChoice.allows(Form.COUNTER_EDGE, f, 2, 0.5));
        f.sinceDefence = FormChoice.NEVER;
        assertFalse(FormChoice.allows(Form.COUNTER_EDGE, f, 3, 100), "never is never, whatever the room");
    }

    @Test
    void theServerBelievesNothingElse() {
        FormChoice.Facts f = ready();
        f.foeAt = 2;
        assertFalse(FormChoice.allows(Form.EDGE_STORM, f, 3, 0.5), "without the streak");
        f.streakFull = true;
        assertTrue(FormChoice.allows(Form.EDGE_STORM, f, 3, 0.5));
        f.stamina = 3.9f;
        assertFalse(FormChoice.allows(Form.EDGE_STORM, f, 3, 0.5), "without stamina");
        f.stamina = 15;
        f.known = EnumSet.of(Form.WIND_BLADE);
        assertFalse(FormChoice.allows(Form.EDGE_STORM, f, 3, 0.5), "without having learnt it");
        assertTrue(FormChoice.allows(Form.WIND_BLADE, f, 3, 0.5), "a lesser one than it could be is no cheat");
        f.light = false;
        assertFalse(FormChoice.allows(Form.WIND_BLADE, f, 3, 0.5), "with a sword");
        f.light = true;
        f.covered = false;
        assertFalse(FormChoice.allows(Form.WIND_BLADE, f, 3, 0.5), "without the guard");
    }

    @Test
    void eachFormIsOneAbility() {
        assertEquals(Optional.of(Form.EDGE_STORM), Form.of(Ability.EDGE_STORM));
        assertEquals(Optional.empty(), Form.of(Ability.DOUBLE_EDGE));
        assertEquals(EnumSet.of(Form.WIND_BLADE, Form.COUNTER_EDGE),
                Form.known(Set.of(Ability.WIND_BLADE, Ability.COUNTER_EDGE, Ability.DOUBLE_EDGE, Ability.BOLT)::contains));
        assertEquals(EnumSet.noneOf(Form.class), Form.known(a -> false));
    }
}
