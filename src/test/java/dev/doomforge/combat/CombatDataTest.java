package dev.doomforge.combat;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.PressResult;
import dev.doomforge.combat.core.StrikeOrder;
import dev.doomforge.combat.core.WeaponKind;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CombatDataTest {
    private static final long NO_DASH = Long.MIN_VALUE;
    private static final ComboTuning T = ComboTuning.defaults();
    private final CombatData data = new CombatData();
    private final Set<ComboFlag> free = EnumSet.noneOf(ComboFlag.class);

    private PressResult press(long now, int seq) { return data.combo.press(now, seq, free, T, false); }

    @Test void aChargeAlreadyGivenUpStillCutsTheHitButNotItsRecovery() {
        press(100, 1);
        data.applyCuts(NO_DASH, 0, 1, WeaponKind.NORMAL);
        assertFalse(data.combo.active());
        assertEquals(PressResult.BUFFERED, press(101, 2));
    }
    @Test void aCastInTheSameTickAsItsChargeFreesTheRecovery() {
        press(100, 1);
        data.applyCuts(NO_DASH, 1, 1, WeaponKind.NORMAL);
        assertEquals(PressResult.STARTED, press(101, 2));
    }
    @Test void aChargeBetweenHitsLeavesTheComboAlone() {
        press(100, 1);
        long end = 100 + T.hit(0).durationTicks();
        data.combo.tick(end, free, T, false);
        data.applyCuts(NO_DASH, 0, 1, WeaponKind.NORMAL);
        press(end + 1, 2);
        assertFalse(data.combo.startsOver());
    }
    /** The server may hear of the ground and of the next jump in one tick, and then it never sees the player stand. */
    @Test void aJumpFromTheGroundIsANewFlight() {
        data.combo.press(100, 1, StrikeOrder.of(Move.AIR), free, MoveTable.SWORD, T, true);
        assertTrue(data.combo.air().struck());
        data.jumped(120);
        assertFalse(data.combo.air().struck());
    }
}
