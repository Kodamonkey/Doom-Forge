package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PartsTest {
    @Test void mirrorSwapsSidesAndUndoesItself() {
        assertEquals(Part.LEFT_FOREARM, Part.RIGHT_FOREARM.mirror());
        assertEquals(Part.RIGHT_SHIN, Part.LEFT_SHIN.mirror());
        assertEquals(Part.LEFT_LEG, Part.RIGHT_LEG.mirror());
        assertEquals(Part.LEFT_ITEM, Part.RIGHT_ITEM.mirror());
        assertEquals(Part.ROOT, Part.ROOT.mirror());
        for (Part p : Part.values()) assertEquals(p, p.mirror().mirror());
    }
    @Test void everyPartHasItsFileName() {
        for (Part p : Part.values()) assertEquals(p, Part.byJsonName(p.jsonName()));
        for (FpPart p : FpPart.values()) assertEquals(p, FpPart.byJsonName(p.jsonName()));
        assertEquals(Part.RIGHT_FOREARM, Part.byJsonName("right_forearm"));
        assertEquals(FpPart.INDEX, FpPart.byJsonName("index"));
    }
    @Test void walkingTakesTheLegsBackUnlessTheClipOwnsTheBody() {
        assertEquals(1f, Layer.UPPER.legWeight(0f));
        assertEquals(0f, Layer.UPPER.legWeight(0.5f));
        assertEquals(0f, Layer.UPPER.legWeight(1f));
        assertEquals(0.5f, Layer.UPPER.legWeight(0.15f), 1e-6);
        assertEquals(1f, Layer.FULL.legWeight(1f));
    }
    @Test void onlyFingerTracksMakeAGesture() {
        Track t = ClipPlaybackTest.LIN;
        Clip arm = new Clip(10, -1, Layer.UPPER, false, java.util.Map.of(), java.util.Map.of(FpPart.RIGHT_ARM, t));
        Clip hand = new Clip(10, -1, Layer.UPPER, false, java.util.Map.of(), java.util.Map.of(FpPart.INDEX, t));
        assertFalse(arm.gesture()); assertTrue(hand.gesture());
    }
}
