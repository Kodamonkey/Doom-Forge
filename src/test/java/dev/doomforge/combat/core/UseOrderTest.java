package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.doomforge.combat.core.UseOrder.Does;
import dev.doomforge.combat.core.UseOrder.Facts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UseOrderTest {
    /** Somebody armed for whom every step from {@code first} on holds, and none before it. */
    static Facts from(int first) {
        Facts f = new Facts();
        f.armed = true;
        f.lanceScene = first <= 1;
        f.offHand = first <= 2;
        f.foeAt = first <= 3 ? 8 : Double.POSITIVE_INFINITY;
        f.resting = first <= 4;
        f.neighbour = first <= 5;
        f.block = first <= 6;
        return f;
    }

    @ParameterizedTest
    @CsvSource({"1,GUARD", "2,OFF_HAND", "3,GUARD", "4,REST", "5,NEIGHBOUR", "6,MINECRAFT", "7,GUARD"})
    void theFirstStepThatHoldsWins(int step, Does does) { assertEquals(does, UseOrder.choose(from(step))); }

    @Test void aFoeFurtherAwayDoesNotCount() {
        Facts f = from(4);
        f.foeAt = 8.1;
        assertEquals(Does.REST, UseOrder.choose(f));
    }
    @Test void aWarningCountsAsAFoe() {
        Facts f = from(4);
        f.warned = true;
        assertEquals(Does.GUARD, UseOrder.choose(f));
    }
    @Test void crouchingTheButtonIsMinecrafts() {
        Facts f = from(7);
        f.crouching = true;
        assertEquals(Does.MINECRAFT, UseOrder.choose(f));
    }
    @Test void withoutAWeaponThereIsNoGuard() {
        Facts f = from(3);
        f.armed = false; f.resting = false; f.neighbour = false; f.block = false;
        assertEquals(Does.MINECRAFT, UseOrder.choose(f));
        f.lanceScene = true;
        assertEquals(Does.GUARD, UseOrder.choose(f), "except in the scene of the lance");
    }
}
