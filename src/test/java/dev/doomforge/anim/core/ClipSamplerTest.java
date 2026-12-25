package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClipSamplerTest {
    static Keyframe k(float tick, float rotX, Ease e) { return new Keyframe(tick, new PartPose(rotX, 0, 0, 0, 0, 0), e); }
    static final Track TR = new Track(Mode.SET, List.of(k(2, 10, Ease.LINEAR), k(10, 90, Ease.EASE_IN)));
    @Test void holdsFirstBeforeAndLastAfter() {
        assertEquals(10f, ClipSampler.sample(TR, 0).rotX(), 1e-5);
        assertEquals(90f, ClipSampler.sample(TR, 50).rotX(), 1e-5);
    }
    @Test void interpolatesWithArrivalEase() { assertEquals(30f, ClipSampler.sample(TR, 6).rotX(), 1e-5); } // 10 + 80 * 0.25
    @Test void singleKeyframeIsConstant() {
        Track one = new Track(Mode.ADD, List.of(k(3, 5, Ease.LINEAR)));
        assertEquals(5f, ClipSampler.sample(one, 0).rotX(), 1e-5); assertEquals(5f, ClipSampler.sample(one, 9).rotX(), 1e-5);
    }
    @Test void localTickLoopsAndClamps() {
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.BODY, TR), Map.of());
        Clip once = new Clip(10, -1, Layer.UPPER, false, Map.of(Part.BODY, TR), Map.of());
        assertEquals(3f, ClipSampler.localTick(loop, 23), 1e-5); assertEquals(8f, ClipSampler.localTick(loop, -2), 1e-5);
        assertEquals(10f, ClipSampler.localTick(once, 23), 1e-5); assertEquals(0f, ClipSampler.localTick(once, -2), 1e-5);
    }
    @Test void trackRejectsUnsortedTicks() {
        assertThrows(IllegalArgumentException.class, () -> new Track(Mode.ADD, List.of(k(3, 0, Ease.LINEAR), k(3, 1, Ease.LINEAR))));
    }
    @Test void aLoopWithAnEntryDoesNotPlayItAgain() {
        Clip c = new Clip(10, -1, Layer.UPPER, true, 4, java.util.Map.of(Part.HEAD, ClipPlaybackTest.LIN), java.util.Map.of());
        assertEquals(2f, ClipSampler.localTick(c, 2), 1e-5); assertEquals(9.5f, ClipSampler.localTick(c, 9.5f), 1e-5);
        assertEquals(4f, ClipSampler.localTick(c, 10), 1e-5); assertEquals(5f, ClipSampler.localTick(c, 23), 1e-5);
    }
}
