package dev.doomforge.bestiary.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.bestiary.core.Tether.Ally;
import java.util.List;
import org.junit.jupiter.api.Test;

class TetherTest {
    private static Ally ally(int id, double distance, double toughness, boolean fighting) {
        return new Ally(id, distance, toughness, fighting, false);
    }

    @Test
    void protectsTheToughestOfThoseWhoFight() {
        assertEquals(2, Tether.choose(0, List.of(ally(1, 3, 16, true), ally(2, 6, 62, true), ally(3, 1, 200, false))));
        assertEquals(3, Tether.choose(0, List.of(ally(3, 8, 20, false))), "or whoever there is");
    }

    @Test
    void keepsItsOwnUntilTheThreadSnaps() {
        List<Ally> close = List.of(ally(1, 15, 16, true), ally(2, 6, 62, true));
        assertEquals(1, Tether.choose(1, close));
        assertEquals(2, Tether.choose(1, List.of(ally(1, 16.5, 16, true), ally(2, 6, 62, true))));
        assertEquals(2, Tether.choose(9, close), "it is gone");
    }

    @Test
    void neverTwoThreadsOnOne() {
        assertEquals(Tether.NOBODY, Tether.choose(0, List.of(new Ally(1, 3, 16, true, true))));
        assertEquals(Tether.NOBODY, Tether.choose(0, List.of(ally(1, 12.5, 16, true))));
    }
}
