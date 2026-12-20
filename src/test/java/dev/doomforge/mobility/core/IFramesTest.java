package dev.doomforge.mobility.core;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class IFramesTest {
    static HitFacts melee() { return new HitFacts(true, false, false, false, false, false); }
    @Test void blocksAttackInsideWindow()  { assertTrue(IFrames.blocks(true, false, melee())); }
    @Test void nothingOutsideWindow()      { assertFalse(IFrames.blocks(false, false, melee())); }
    @Test void nothingWhileAttacking()     { assertFalse(IFrames.blocks(true, true, melee())); }
    @Test void ignoresDamageWithoutAttacker() { assertFalse(IFrames.blocks(true, false, new HitFacts(false, false, false, false, false, false))); }
    @Test void sameExclusionsAsEpicFightDodge() {
        assertFalse(IFrames.blocks(true, false, new HitFacts(true, true, false, false, false, false)));
        assertFalse(IFrames.blocks(true, false, new HitFacts(true, false, true, false, false, false)));
        assertFalse(IFrames.blocks(true, false, new HitFacts(true, false, false, true, false, false)));
        assertFalse(IFrames.blocks(true, false, new HitFacts(true, false, false, false, true, false)));
        assertFalse(IFrames.blocks(true, false, new HitFacts(true, false, false, false, false, true)));
    }
}
