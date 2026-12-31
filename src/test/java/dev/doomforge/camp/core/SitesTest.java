package dev.doomforge.camp.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

class SitesTest {
    private static Sites.Site site(long at, double away, boolean lived, boolean inside) { return new Sites.Site(at, away, lived, inside); }

    @Test
    void theNearestWhereNobodyLives() {
        assertEquals(OptionalLong.of(2), Sites.choose(List.of(site(1, 50, true, false), site(2, 300, false, false), site(3, 400, false, false))));
    }

    @Test
    void ifThereIsNoneTheNearestWithNobodyInside() {
        assertEquals(OptionalLong.of(3), Sites.choose(List.of(site(1, 50, true, true), site(2, 300, true, false), site(3, 200, true, false))));
    }

    @Test
    void neverOneInWhichSomebodySleeps() {
        assertEquals(OptionalLong.empty(), Sites.choose(List.of(site(1, 50, true, true))));
        assertEquals(OptionalLong.empty(), Sites.choose(List.of()));
    }
}
