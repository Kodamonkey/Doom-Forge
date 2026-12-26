package dev.doomforge.combat.core;

import static dev.doomforge.combat.core.Defense.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class DefenseRuleTest {
    @Test void farnessGoesFirst() { assertEquals(FARNESS, DefenseRule.first(true, true, true, true, true)); }
    @Test void aegisGoesBeforeTheDash() { assertEquals(AEGIS, DefenseRule.first(false, true, true, true, true)); }
    @Test void theDashGoesBeforeTheParry() { assertEquals(DASH, DefenseRule.first(false, false, true, true, true)); }
    @Test void aParryGoesBeforeTheGuard() { assertEquals(PARRY, DefenseRule.first(false, false, false, true, true)); }
    @Test void theGuardIsLast() { assertEquals(GUARD, DefenseRule.first(false, false, false, false, true)); }
    @Test void withNothingUpTheHitLands() { assertEquals(NONE, DefenseRule.first(false, false, false, false, false)); }

    @Test void withTheNewCoreTheParryGoesBeforeTheDash() {
        assertEquals(FARNESS, DefenseRule.withNewCore(true, true, true, true, true));
        assertEquals(AEGIS, DefenseRule.withNewCore(false, true, true, true, true));
        assertEquals(PARRY, DefenseRule.withNewCore(false, false, true, true, true));
        assertEquals(DASH, DefenseRule.withNewCore(false, false, false, true, true));
        assertEquals(GUARD, DefenseRule.withNewCore(false, false, false, false, true));
        assertEquals(NONE, DefenseRule.withNewCore(false, false, false, false, false));
    }
}
