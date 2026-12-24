package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.sorcery.core.ConvergenceMath.Phase;
import org.junit.jupiter.api.Test;

class ConvergenceMathTest {
    static final ConvergenceTuning T = SorceryTuning.defaults().convergence();

    @Test void lightsComeOneAfterTheOtherAndThenFuse() {
        assertEquals(Phase.FIRST_LIGHT, ConvergenceMath.phase(0, T));
        assertEquals(Phase.FIRST_LIGHT, ConvergenceMath.phase(9, T));
        assertEquals(Phase.SECOND_LIGHT, ConvergenceMath.phase(10, T));
        assertEquals(Phase.SECOND_LIGHT, ConvergenceMath.phase(19, T));
        assertEquals(Phase.FUSED, ConvergenceMath.phase(20, T));
        assertEquals(Phase.FUSED, ConvergenceMath.phase(500, T));
    }
    @Test void growsFromFusedToFull() {
        assertEquals(0f, ConvergenceMath.power(0, T));
        assertEquals(0f, ConvergenceMath.power(20, T));
        assertEquals(0.5f, ConvergenceMath.power(30, T), 1e-6);
        assertEquals(1f, ConvergenceMath.power(40, T));
        assertEquals(1f, ConvergenceMath.power(90, T));
    }
    @Test void damageGrowsWithPower() {
        assertEquals(T.minDamage(), ConvergenceMath.damage(20, T), 1e-6);
        assertEquals(T.maxDamage(), ConvergenceMath.damage(40, T), 1e-6);
    }
    @Test void equalFuseAndFullIsFullAtOnce() {
        ConvergenceTuning odd = new ConvergenceTuning(80, 20, 20, 100, 400, 30, 40, 1.2, 48, false);
        assertEquals(1f, ConvergenceMath.power(20, odd));
        assertEquals(0f, ConvergenceMath.power(19, odd));
    }
}
