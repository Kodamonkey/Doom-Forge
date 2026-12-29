package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SwiftnessTest {
    private static final double WALKING = 0.1;

    /** Minecraft's own share of the view that goes with the speed. */
    private static double minecraft(double speed) { return (speed / WALKING + 1) / 2; }

    @Test
    void theViewIsTheOneOfWhoeverIsNotSwift() {
        for (double sprint : new double[] {1, 1.3}) {
            double swift = WALKING * sprint * 1.2;
            assertEquals(minecraft(WALKING * sprint),
                    Swiftness.view(minecraft(swift), swift, swift, 0.2, WALKING), 1e-9);
        }
    }

    @Test
    void whoeverIsHeldInPlaceKeepsTheViewOfWalking() {
        assertEquals(1, Swiftness.view(minecraft(0), 0, WALKING * 1.2, 0.2, WALKING), 1e-9);
    }

    @Test
    void withNothingToTakeOutTheViewStays() {
        assertEquals(1.15, Swiftness.view(1.15, 0.13, 0.13, 0, WALKING), 1e-9);
    }

    /** What the owner asked for: twice as many dashes. A roll is not dearer. */
    @Test
    void aFullBarPaysForTenDashes() {
        float dash = MobilityTuning.defaults().cost(MobilityMove.DASH);
        assertEquals(10, dev.doomforge.stamina.core.StaminaTuning.defaults().max() / dash, 1e-6);
        assertTrue(MobilityTuning.defaults().cost(MobilityMove.ROLL) <= dash);
    }
}
