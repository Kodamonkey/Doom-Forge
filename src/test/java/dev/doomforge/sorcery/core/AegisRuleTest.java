package dev.doomforge.sorcery.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AegisRuleTest {
    static final Vec NORTH = new Vec(0, 0, 1);

    static Vec at(double deg) { return new Vec(Math.sin(Math.toRadians(deg)), 0, Math.cos(Math.toRadians(deg))); }

    @Test void coneIs120Degrees() {
        assertTrue(AegisRule.inCone(NORTH, at(0), 120));
        assertTrue(AegisRule.inCone(NORTH, at(59), 120));
        assertFalse(AegisRule.inCone(NORTH, at(61), 120));
        assertTrue(AegisRule.inCone(NORTH, Vec.ZERO, 120));
    }

    @Test void blocksFrontalHitOnly() {
        assertTrue(AegisRule.blocks(true, NORTH, new AegisHit(false, at(10), false, false), 120));
        assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(false, at(150), false, false), 120));
        assertFalse(AegisRule.blocks(false, NORTH, new AegisHit(false, at(0), false, false), 120));
    }

    @Test void neverBlocksWithoutOriginExplosionOrUnblockable() {
        assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(false, null, false, false), 120));
        assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(false, at(0), true, false), 120));
        assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(false, at(0), false, true), 120));
    }

    @Test void ignoresSelfInflicted() {
        assertFalse(AegisRule.blocks(true, NORTH, new AegisHit(true, at(0), false, false), 120));
    }
}
