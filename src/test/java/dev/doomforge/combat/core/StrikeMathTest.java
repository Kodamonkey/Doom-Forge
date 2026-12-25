package dev.doomforge.combat.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StrikeMathTest {
    static final HitSpec H1 = new HitSpec(3, 8, 0.75f, 0.25f);
    @Test void hitDamageScalesWeapon()         { assertEquals(4.5f, StrikeMath.hitDamage(6f, H1), 1e-6); }
    @Test void secondaryIsHalfWithoutSweep()   { assertEquals(2.25f, StrikeMath.secondaryDamage(4.5f, 0.5f, 0f), 1e-6); }
    @Test void secondaryUsesSweepWhenHigher()  { assertEquals(4.375f, StrikeMath.secondaryDamage(4.5f, 0.5f, 0.75f), 1e-6); }
    @Test void secondaryNeverExceedsHit()      { assertEquals(1.0f, StrikeMath.secondaryDamage(1.0f, 0.5f, 0.75f), 1e-6); }
    @Test void knockbackAddsHalfPerEnchantLevel() { assertEquals(1.25f, StrikeMath.knockback(H1.knockback(), 2f), 1e-6); }
}
