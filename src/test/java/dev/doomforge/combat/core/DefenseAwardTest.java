package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;
import dev.doomforge.foe.core.BlowPower;
import org.junit.jupiter.api.Test;

class DefenseAwardTest {
    @Test void aParryGivesALittleBackAndAPerfectOneMore() {
        assertEquals(new DefenseAward(1, 5, true, 0, 0), DefenseAward.of(Parry.NORMAL));
        assertEquals(new DefenseAward(3, 10, true, 0, 0), DefenseAward.of(Parry.PERFECT));
        assertThrows(IllegalArgumentException.class, () -> DefenseAward.of(Parry.NONE));
    }

    @Test void aPerfectStepOpensOnlyWhoeverStrikesInRed() {
        for (BlowPower power : new BlowPower[] {BlowPower.NORMAL, BlowPower.STRONG, BlowPower.MAGIC}) {
            assertEquals(new DefenseAward(3, 0, false, 0, 0), DefenseAward.step(power, true, 3), power.toString());
        }
        assertEquals(new DefenseAward(3, 0, true, 25, 20), DefenseAward.step(BlowPower.UNSTOPPABLE, false, 3));
        assertEquals(new DefenseAward(3, 0, true, 25, 30), DefenseAward.step(BlowPower.UNSTOPPABLE, true, 3));
    }
}
