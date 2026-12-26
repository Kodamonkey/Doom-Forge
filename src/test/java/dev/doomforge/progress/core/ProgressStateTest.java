package dev.doomforge.progress.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProgressStateTest {
    @Test
    void badStoredNumbersAreCorrected() {
        ProgressState s = new ProgressState(Map.of(EmberSource.FORGE, 99, EmberSource.OREN, -4), List.of(), List.of(), -3);
        assertEquals(6, s.earned());
        assertEquals(0, s.storedCharges());
        assertEquals(1 * 4, s.award(EmberSource.OREN));
    }

    @Test
    void aGiftWorthMoreThanWasEarnedLeavesNoDebt() {
        ProgressState s = new ProgressState();
        s.award(EmberSource.FORGE);
        s.setKnown(List.of(Ability.values()));
        assertEquals(0, s.embers());
        s.melt();
        assertEquals(1, s.embers());
        assertTrue(s.known().isEmpty());
    }

    /** One of before the twin blades branch, who had learnt everything and had beaten Vhal. */
    @Test
    void anOldTreeGetsWhatVhalOwesOnceAndCanGrow() {
        Map<EmberSource, Integer> earned = Map.of(EmberSource.FORGE, 6, EmberSource.HEART, 6, EmberSource.KNIGHT, 3,
                EmberSource.ARCANIST, 3, EmberSource.OREN, 1, EmberSource.YSRA, 1, EmberSource.GORM, 1);
        ProgressState s = new ProgressState(earned, List.of(Ability.values()).subList(0, 17), List.of(Seal.values()), 3);
        assertEquals(3, s.embers());
        assertFalse(s.knows(Ability.DOUBLE_EDGE));
        assertEquals(9, s.award(EmberSource.VHAL));
        assertEquals(0, s.award(EmberSource.VHAL));
        assertEquals(12, s.embers());
        for (Ability a : List.of(Ability.values()).subList(17, 22)) {
            assertEquals(Purchase.OK, s.learn(a), a.name());
        }
        assertEquals(3, s.embers());
    }

    @Test
    void theDoorNeedsTheThreeSeals() {
        ProgressState s = new ProgressState();
        assertTrue(s.grant(Seal.OREN));
        assertFalse(s.grant(Seal.OREN));
        s.grant(Seal.YSRA);
        assertFalse(s.doorOpen());
        s.grant(Seal.GORM);
        assertTrue(s.doorOpen());
    }

    @Test
    void theFlaskGivesWhatItHolds() {
        ProgressState s = new ProgressState();
        assertFalse(s.drink(3));
        s.fillFlask(4);
        assertEquals(3, s.charges(3), "losing the deeper flask loses its extra drink");
        assertTrue(s.drink(3));
        assertTrue(s.drink(3));
        assertTrue(s.drink(3));
        assertFalse(s.drink(3));
        assertEquals(0, s.charges(3));
    }
}
