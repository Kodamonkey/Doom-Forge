package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class HitSpecTest {
    @Test void clampsImpactIntoDuration() { assertEquals(7, new HitSpec(9, 8, 1f, 0f).impactTick()); }
    @Test void durationAtLeastOne()       { assertEquals(1, new HitSpec(0, 0, 1f, 0f).durationTicks()); }
    @Test void noNegatives()              { HitSpec h = new HitSpec(-2, 8, -1f, -1f);
                                            assertEquals(0, h.impactTick()); assertEquals(0f, h.damageFraction()); assertEquals(0f, h.knockback()); }
    @Test void hitWrapsAround()           { assertEquals(ComboTuning.defaults().hit(0), ComboTuning.defaults().hit(3)); }
    @Test void emptyHitsFallBackToDefaults() {
        assertEquals(3, new ComboTuning(true, List.of(), 10, 0, 100, 0.5f, 2).hitCount());
    }
}
