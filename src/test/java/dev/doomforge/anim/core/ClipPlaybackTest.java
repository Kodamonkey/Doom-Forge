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
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, null);
        assertEquals(0f, p.weight(100), 1e-5); assertEquals(0.5f, p.weight(100.5f), 1e-5); assertEquals(1f, p.weight(101), 1e-5);
    }
    @Test void chainedStartsFromThePoseOnScreen() {
        ClipPlayback before = new ClipPlayback(C, 100, 3, 8, null);
        ClipPlayback p = new ClipPlayback(C, 108, 3, 8, before);
        assertPose(100f, 1f, p, 108);                      // where the first one ended, not the new start
        assertPose(100f + (40f / 6 - 100f) / 2, 1f, p, 108.5);
        assertPose(40f / 3, 1f, p, 109);
    }
    @Test void chainedOverAFadingClipDoesNotJump() {
        ClipPlayback before = new ClipPlayback(C, 100, 3, 8, null);
        ClipPlayback p = new ClipPlayback(C, 109.5, 3, 8, before);
        assertPose(100f, 0.5f, p, 109.5);
        assertEquals(0.75f, p.sample(Part.RIGHT_ARM, 110).orElseThrow().weight(), 1e-4);
        assertEquals(1f, p.sample(Part.RIGHT_ARM, 110.5).orElseThrow().weight(), 1e-4);
    }
    @Test void chainedOverAFinishedClipIsAFreshStart() {
        ClipPlayback before = new ClipPlayback(C, 100, 3, 8, null);
        assertPose(0f, 0f, new ClipPlayback(C, 120, 3, 8, before), 120);
    }
    static void assertPose(float rotX, float weight, ClipPlayback p, double now) {
        ClipPlayback.Sample s = p.sample(Part.RIGHT_ARM, now).orElseThrow();
        assertEquals(rotX, s.pose().rotX(), 1e-3); assertEquals(weight, s.weight(), 1e-4);
    }
    @Test void fadesOutThenFinishes() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, null);
        assertEquals(1f, p.weight(108), 1e-5); assertEquals(0.5f, p.weight(109.5f), 1e-5);
        assertTrue(p.finished(111)); assertTrue(p.sample(Part.RIGHT_ARM, 111).isEmpty());
    }
    @Test void stopFadesFromNow() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, null);
        p.stop(104);
        assertEquals(0.5f, p.weight(105.5f), 1e-5); assertTrue(p.finished(107));
    }
    @Test void sampleUsesWarpedTime() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, null);
        assertEquals(40f, p.sample(Part.RIGHT_ARM, 103).orElseThrow().pose().rotX(), 1e-4);
        assertEquals(Mode.SET, p.sample(Part.RIGHT_ARM, 103).orElseThrow().mode());
    }
    @Test void missingTrackIsEmpty() { assertTrue(new ClipPlayback(C, 100, 3, 8, null).sample(Part.HEAD, 103).isEmpty()); }
    @Test void loopNeverFinishes() {
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.RIGHT_ARM, LIN), Map.of());
        assertFalse(new ClipPlayback(loop, 0, -1, 10, null).finished(1000));
    }
    @Test void stopDuringFadeInNeverJumpsUp() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, null);
        p.stop(100.5f);
        assertEquals(0.5f, p.weight(100.5f), 1e-5); assertEquals(0.25f, p.weight(102), 1e-5);
    }
    @Test void stoppedLoopFreezesAndFinishes() {
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.RIGHT_ARM, LIN), Map.of());
        ClipPlayback p = new ClipPlayback(loop, 0, -1, 10, null);
        p.stop(23);
        assertEquals(30f, p.sample(Part.RIGHT_ARM, 25).orElseThrow().pose().rotX(), 1e-4);
        assertTrue(p.finished(26));
    }
    @Test void staysSmoothInAVeryOldWorld() {
        long start = 1L << 30;                             // a float no longer tells these ticks apart
        ClipPlayback p = new ClipPlayback(C, start, 3, 8, null);
        assertEquals(20f, p.sample(Part.RIGHT_ARM, start + 1.5).orElseThrow().pose().rotX(), 1e-4);
        p.stop(start + 4);
        assertEquals(0.5f, p.weight(start + 5.5), 1e-5); assertTrue(p.finished(start + 7));
    }
    @Test void aPartTheNewClipLeavesAloneFadesOut() {
        Clip head = new Clip(10, -1, Layer.UPPER, false, Map.of(Part.HEAD, LIN), Map.of());
        ClipPlayback p = new ClipPlayback(head, 105, 0, 10, new ClipPlayback(C, 100, 4, 10, null));
        assertPose(50f, 1f, p, 105);
        assertPose(50f, 0.5f, p, 105.5);
        assertTrue(p.sample(Part.RIGHT_ARM, 106).isEmpty());
    }
    static final Clip DASH = new Clip(10, 6, Layer.FULL, false, Map.of(Part.RIGHT_LEG, LIN), Map.of());
    @Test void aFullClipGivesTheLegsBackToTheWalkAfterItsContact() {
        ClipPlayback p = new ClipPlayback(DASH, 100, 5, 12, null);
        assertEquals(1f, p.legShare(105, 1f), 1e-5);
        assertEquals(0.5f, p.legShare(106.5, 1f), 1e-5);
        assertEquals(0f, p.legShare(108, 1f), 1e-5);
        assertEquals(1f, p.legShare(108, 0f), 1e-5);
    }
    @Test void aFullClipWithoutContactKeepsTheLegs() {
        Clip jump = new Clip(10, -1, Layer.FULL, false, Map.of(Part.RIGHT_LEG, LIN), Map.of());
        assertEquals(1f, new ClipPlayback(jump, 100, 0, 10, null).legShare(109, 1f), 1e-5);
    }
    @Test void theLegsChangeHandsDuringTheFadeIn() {
        ClipPlayback dash = new ClipPlayback(DASH, 100, 5, 12, null);
        ClipPlayback hit = new ClipPlayback(C, 103, 3, 8, dash);
        assertEquals(1f, hit.legShare(103, 1f), 1e-5);
        assertEquals(0.5f, hit.legShare(103.5, 1f), 1e-5);
        assertEquals(0f, hit.legShare(104, 1f), 1e-5);
        ClipPlayback again = new ClipPlayback(DASH, 106, 5, 12, hit);
        assertEquals(0f, again.legShare(106, 1f), 1e-5);
        assertEquals(1f, again.legShare(107, 1f), 1e-5);
    }
    @Test void anInterruptedLoopComesBackAsFarAlongAsItWouldBe() {
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.RIGHT_ARM, LIN), Map.of());
        ClipPlayback charge = new ClipPlayback(loop, 100, 0, 0, null);
        ClipPlayback dash = new ClipPlayback(DASH, 104, 5, 12, charge);
        ClipPlayback again = charge.resumed(116, dash, false);
        assertPose(ClipSampler.sample(LIN, 7).rotX(), 1f, again, 117);
        assertEquals(0.5f, again.weight(116.5), 1e-5);
        assertFalse(again.finished(500));
    }
    @Test void elapsedTicksOfAResumedLoopCountFromItsFirstStart() {
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(Part.RIGHT_ARM, LIN), Map.of());
        ClipPlayback charge = new ClipPlayback(loop, 100, 0, 0, null);
        ClipPlayback again = charge.resumed(116, new ClipPlayback(DASH, 104, 5, 12, charge), false);
        assertEquals(17f, again.elapsedTicks(117), 1e-5);
    }
    @Test void aResumedLoopNeverLeftTheFirstPersonView() {
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(), Map.of(FpPart.RIGHT_ARM, LIN));
        ClipPlayback charge = new ClipPlayback(loop, 100, 0, 0, null);
        ClipPlayback again = charge.resumed(116, new ClipPlayback(DASH, 104, 5, 12, charge), false);
        ClipPlayback.Sample first = again.sampleFirstPerson(FpPart.RIGHT_ARM, 116).orElseThrow();
        assertEquals(1f, first.weight(), 1e-5);
        assertEquals(ClipSampler.sample(LIN, 6).rotX(), first.pose().rotX(), 1e-4);
    }
    @Test void aStoppedLoopIsEndingAtOnce() {
        ClipPlayback p = new ClipPlayback(new Clip(10, -1, Layer.UPPER, true, Map.of(), Map.of()), 100, 0, 0, null);
        assertFalse(p.ending(110));
        p.stop(110);
        assertTrue(p.ending(110));
    }
    @Test void theOtherSideStartsFromTheMirroredPose() {
        Track turned = new Track(Mode.SET, List.of(new Keyframe(0, new PartPose(10, 20, 30, 1, 2, 3), Ease.LINEAR)));
        Clip clip = new Clip(10, -1, Layer.UPPER, false, Map.of(Part.RIGHT_ARM, turned), Map.of(FpPart.RIGHT_ARM, turned));
        ClipPlayback before = new ClipPlayback(clip, 100, -1, 10, null);
        ClipPlayback after = ClipPlayback.onTheOtherSide(clip, 104, -1, 10, before);
        ClipPlayback.Sample left = after.sample(Part.LEFT_ARM, 104).orElseThrow();
        assertEquals(new PartPose(10, 20, 30, 1, 2, 3).mirrored(), left.pose());
        assertEquals(1f, left.weight(), 1e-5);
        assertEquals(0f, after.sampleFirstPerson(FpPart.RIGHT_ARM, 104).orElseThrow().weight(), 1e-5);
    }
    @Test void aLoopResumedAfterAnotherGestureComesFromItsPose() {
        Track still = new Track(Mode.ADD, List.of(new Keyframe(0, new PartPose(50, 0, 0, 0, 0, 0), Ease.LINEAR)));
        Clip loop = new Clip(10, -1, Layer.UPPER, true, Map.of(), Map.of(FpPart.THUMB, LIN));
        Clip other = new Clip(10, -1, Layer.UPPER, false, Map.of(), Map.of(FpPart.THUMB, still));
        ClipPlayback charge = new ClipPlayback(loop, 100, 0, 0, null);
        ClipPlayback again = charge.resumed(114, new ClipPlayback(other, 104, -1, 10, charge), false);
        assertEquals(50f, again.sampleFirstPerson(FpPart.THUMB, 114).orElseThrow().pose().rotX(), 1e-4);
    }
    static final Clip HELD = new Clip(10, -1, Layer.UPPER, true, Map.of(), Map.of(FpPart.RIGHT_ARM, LIN));
    @Test void aHandThatNeverLeftTheViewDoesNotFadeInAgain() {
        ClipPlayback charge = new ClipPlayback(HELD, 100, 0, 0, null);
        ClipPlayback cast = new ClipPlayback(new Clip(10, -1, Layer.UPPER, false, Map.of(), Map.of(FpPart.RIGHT_ARM, LIN)),
                108, -1, 10, new ClipPlayback(DASH, 104, 5, 12, charge));
        assertEquals(0f, cast.sampleFirstPerson(FpPart.RIGHT_ARM, 108).orElseThrow().weight(), 1e-5);
        cast.takeFirstPerson(charge, 108);
        ClipPlayback.Sample first = cast.sampleFirstPerson(FpPart.RIGHT_ARM, 108).orElseThrow();
        assertEquals(1f, first.weight(), 1e-5);
        assertEquals(ClipSampler.sample(LIN, 8).rotX(), first.pose().rotX(), 1e-4);
    }
    @Test void takingTheFirstPersonForgetsWhatWasThere() {
        ClipPlayback dash = new ClipPlayback(DASH, 104, 5, 12, new ClipPlayback(HELD, 100, 0, 0, null));
        assertTrue(dash.sampleFirstPerson(FpPart.RIGHT_ARM, 104).isPresent());
        dash.takeFirstPerson(new ClipPlayback(DASH, 100, 5, 12, null), 104);
        assertTrue(dash.sampleFirstPerson(FpPart.RIGHT_ARM, 104).isEmpty());
    }
    @Test void aLoopResumedTwiceKeepsCounting() {
        ClipPlayback charge = new ClipPlayback(HELD, 100, 0, 0, null);
        ClipPlayback again = charge.resumed(109, new ClipPlayback(C, 104, 3, 8, charge), false);
        assertEquals(17f, again.resumed(116, null, false).elapsedTicks(117), 1e-5);
    }
    @Test void elapsedTicksStandStillOnceItFadesOut() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, null);
        assertEquals(0f, p.elapsedTicks(99), 1e-5); assertEquals(2.5f, p.elapsedTicks(102.5), 1e-5);
        p.stop(104);
        assertEquals(4f, p.elapsedTicks(106), 1e-5);
    }
}
