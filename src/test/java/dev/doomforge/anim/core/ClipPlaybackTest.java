package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClipPlaybackTest {
    static final Track LIN = new Track(Mode.SET, List.of(
            new Keyframe(0, new PartPose(0, 0, 0, 0, 0, 0), Ease.LINEAR),
            new Keyframe(10, new PartPose(100, 0, 0, 0, 0, 0), Ease.LINEAR)));
    static final Clip C = new Clip(10, 4, Layer.UPPER, false, Map.of(Part.RIGHT_ARM, LIN), Map.of());
    @Test void fadesInWhenFresh() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, false);
        assertEquals(0f, p.weight(100), 1e-5); assertEquals(0.5f, p.weight(100.5f), 1e-5); assertEquals(1f, p.weight(101), 1e-5);
    }
    @Test void chainedStartsAtFullWeight() { assertEquals(1f, new ClipPlayback(C, 100, 3, 8, true).weight(100), 1e-5); }
    @Test void fadesOutThenFinishes() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, true);
        assertEquals(1f, p.weight(108), 1e-5); assertEquals(0.5f, p.weight(109.5f), 1e-5);
        assertTrue(p.finished(111)); assertTrue(p.sample(Part.RIGHT_ARM, 111).isEmpty());
    }
    @Test void stopFadesFromNow() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, true);
        p.stop(104);
        assertEquals(0.5f, p.weight(105.5f), 1e-5); assertTrue(p.finished(107));
    }
    @Test void sampleUsesWarpedTime() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, true);
        assertEquals(40f, p.sample(Part.RIGHT_ARM, 103).orElseThrow().pose().rotX(), 1e-4);
        assertEquals(Mode.SET, p.sample(Part.RIGHT_ARM, 103).orElseThrow().mode());
    }
    @Test void missingTrackIsEmpty() { assertTrue(new ClipPlayback(C, 100, 3, 8, true).sample(Part.HEAD, 103).isEmpty()); }
    @Test void loopNeverFinishes() {
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.RIGHT_ARM, LIN), Map.of());
        assertFalse(new ClipPlayback(loop, 0, -1, 10, true).finished(1000));
    }
    @Test void stopDuringFadeInNeverJumpsUp() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, false);
        p.stop(100.5f);
        assertEquals(0.5f, p.weight(100.5f), 1e-5); assertEquals(0.25f, p.weight(102), 1e-5);
    }
    @Test void stoppedLoopFreezesAndFinishes() {
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.RIGHT_ARM, LIN), Map.of());
        ClipPlayback p = new ClipPlayback(loop, 0, -1, 10, true);
        p.stop(23);
        assertEquals(30f, p.sample(Part.RIGHT_ARM, 25).orElseThrow().pose().rotX(), 1e-4);
        assertTrue(p.finished(26));
    }
    @Test void staysSmoothInAVeryOldWorld() {
        long start = 1L << 30;                             // a float no longer tells these ticks apart
        ClipPlayback p = new ClipPlayback(C, start, 3, 8, true);
        assertEquals(20f, p.sample(Part.RIGHT_ARM, start + 1.5).orElseThrow().pose().rotX(), 1e-4);
        p.stop(start + 4);
        assertEquals(0.5f, p.weight(start + 5.5), 1e-5); assertTrue(p.finished(start + 7));
    }
}
