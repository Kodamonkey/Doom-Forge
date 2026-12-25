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
}
