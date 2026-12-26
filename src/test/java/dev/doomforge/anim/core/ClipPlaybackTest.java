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

    /** The same turn of the hips and of an arm, once around. */
    static final Track AROUND = new Track(Mode.ADD, List.of(
            new Keyframe(0, PartPose.ZERO, Ease.LINEAR), new Keyframe(10, new PartPose(600, 0, 0, 0, 0, 0), Ease.LINEAR)));
    static final Clip ROLL = new Clip(10, 6, Layer.FULL, false, Map.of(Part.ROOT, AROUND, Part.RIGHT_ARM, AROUND), Map.of());
    static final Clip NOD = new Clip(10, 4, Layer.UPPER, false, Map.of(Part.HEAD, LIN), Map.of());
    static final Clip SOFT = new Clip(10, 3, Layer.FULL, false, 0, 2.5f, Map.of(Part.ROOT, AROUND), Map.of());

    @Test void anImpactHoldsThePoseAndItCatchesUp() {
        ClipPlayback p = new ClipPlayback(C, 100, 4, 10, null);
        float before = p.sample(Part.RIGHT_ARM, 106).orElseThrow().pose().rotX();
        p.hold(104, 1);
        float landed = p.sample(Part.RIGHT_ARM, 104).orElseThrow().pose().rotX();
        assertTrue(p.sample(Part.RIGHT_ARM, 105).orElseThrow().pose().rotX() - landed < 0.11f * 10);
        assertTrue(p.sample(Part.RIGHT_ARM, 106).orElseThrow().pose().rotX() < before);
        assertEquals(before + 10, p.sample(Part.RIGHT_ARM, 107).orElseThrow().pose().rotX(), 0.01f);
        assertTrue(p.ending(110));
    }

    @Test void theLegsAreGivenBackOnTimeWhateverTheImpact() {
        ClipPlayback p = new ClipPlayback(DASH, 100, 6, 10, null);
        float before = p.legShare(107.5, 1);
        p.hold(106, 3);
        assertEquals(before, p.legShare(107.5, 1));
    }

    @Test void theNextClipIsNotLate() {
        ClipPlayback p = new ClipPlayback(C, 100, 4, 10, null);
        p.hold(104, 3);
        ClipPlayback next = new ClipPlayback(C, 105, 4, 10, p);
        assertEquals(20, next.sample(Part.RIGHT_ARM, 107).orElseThrow().pose().rotX(), 0.01f);
    }

    @Test void aClipBlendsForAsLongAsItSays() {
        ClipPlayback p = new ClipPlayback(SOFT, 100, 3, 10, null);
        assertEquals(0.4f, p.sample(Part.ROOT, 101).orElseThrow().weight(), 1e-4f);
        assertEquals(1f, p.sample(Part.ROOT, 102.5).orElseThrow().weight(), 1e-4f);
    }

    /** At tick 4 the hips are at 240 degrees: 120 more and they are upright. */
    @Test void cutPastHalfATurnTheBodyFinishesItAndAnArmDoesNot() {
        ClipPlayback roll = new ClipPlayback(ROLL, 100, 6, 10, null).unwinding();
        ClipPlayback next = new ClipPlayback(NOD, 104, 4, 10, roll);
        assertEquals(-120, next.sample(Part.ROOT, 104).orElseThrow().pose().rotX(), 0.01f);
        assertEquals(240, next.sample(Part.RIGHT_ARM, 104).map(s -> s.pose().rotX()).orElseThrow(), 0.01f);
        ClipPlayback early = new ClipPlayback(C, 102, 4, 10, roll);
        assertEquals(120, early.sample(Part.ROOT, 102).orElseThrow().pose().rotX(), 0.01f);
    }

    @Test void stoppedPastHalfATurnItFinishesItToo() {
        ClipPlayback roll = new ClipPlayback(ROLL, 100, 6, 10, null).unwinding();
        assertEquals(239.9f, roll.sample(Part.ROOT, 103.999).orElseThrow().pose().rotX(), 0.1f);
        roll.stop(104);
        assertEquals(-120, roll.sample(Part.ROOT, 105).orElseThrow().pose().rotX(), 0.01f);
    }

    /** Upside down when it is cut, it passes over its back, where the hips are nearer the ground than at either end. */
    @Test void whileItFinishesTheTurnItLiesOnTheGround() {
        Track upright = new Track(Mode.ADD, List.of(new Keyframe(0, PartPose.ZERO, Ease.LINEAR)));
        Clip blow = new Clip(10, 3, Layer.FULL, false, 0, 2f, Map.of(Part.ROOT, upright), Map.of());
        ClipPlayback next = new ClipPlayback(blow, 103, 3, 10, new ClipPlayback(ROLL, 100, 6, 10, null).unwinding());
        assertEquals(0, next.sample(Part.ROOT, 103).orElseThrow().pose().offY(), 0.01f);
        assertEquals(8, next.sample(Part.ROOT, 104).orElseThrow().pose().offY(), 0.01f);
        assertEquals(0, next.sample(Part.ROOT, 105).orElseThrow().pose().offY(), 0.01f);
        ClipPlayback soon = new ClipPlayback(blow, 101, 3, 10, new ClipPlayback(ROLL, 100, 6, 10, null).unwinding());
        assertEquals(0, soon.sample(Part.ROOT, 101.5).orElseThrow().pose().offY(), 0.01f, "not yet over");
    }

    /** The combat as it was: a turn that is cut is undone at the height it had. */
    @Test void onlyATurnThatIsFinishedLiesDown() {
        Track upright = new Track(Mode.ADD, List.of(new Keyframe(0, PartPose.ZERO, Ease.LINEAR)));
        Clip blow = new Clip(10, 3, Layer.FULL, false, 0, 2f, Map.of(Part.ROOT, upright), Map.of());
        ClipPlayback next = new ClipPlayback(blow, 103, 3, 10, new ClipPlayback(ROLL, 100, 6, 10, null));
        for (double now = 103; now <= 105; now += 0.25) {
            assertEquals(0, next.sample(Part.ROOT, now).orElseThrow().pose().offY(), 0.001f, "at " + now);
        }
    }

    @Test void withoutBeingToldToTheTurnIsKeptAsItIs() {
        ClipPlayback roll = new ClipPlayback(ROLL, 100, 6, 10, null);
        ClipPlayback next = new ClipPlayback(C, 104, 4, 10, roll);
        assertEquals(240, next.sample(Part.ROOT, 104).orElseThrow().pose().rotX(), 0.01f);
    }

    /** A blow to the left turns the hips to the left. */
    @Test void saysWhichWayTheBodyTurns() {
        Track left = new Track(Mode.ADD, List.of(new Keyframe(0, PartPose.ZERO, Ease.LINEAR),
                new Keyframe(10, new PartPose(0, -50, 0, 0, 0, 0), Ease.LINEAR)));
        Clip blow = new Clip(10, 4, Layer.UPPER, false, Map.of(Part.ROOT, left), Map.of());
        assertEquals(-5, new ClipPlayback(blow, 100, 4, 10, null).turning(104), 0.01f);
        assertEquals(0, new ClipPlayback(C, 100, 4, 10, null).turning(104));
    }
    private static Clip hands(Map<FpPart, Track> tracks) { return new Clip(10, 4, Layer.FULL, false, Map.of(), tracks); }
    private static Track eyes(float x) { return new Track(Mode.ADD, List.of(new Keyframe(0, new PartPose(x, 0, 0, 0, 0, 0), Ease.LINEAR))); }
    @Test void theSecondHandCopiesTheFirstUnlessTheClipHasOneOfItsOwn() {
        Clip one = hands(Map.of(FpPart.RIGHT_ARM, eyes(10), FpPart.ITEM, eyes(20)));
        Clip two = hands(Map.of(FpPart.RIGHT_ARM, eyes(10), FpPart.ITEM, eyes(20), FpPart.LEFT_ARM, eyes(-30), FpPart.LEFT_ITEM, eyes(-40)));
        assertFalse(one.twoHanded()); assertTrue(two.twoHanded());
        ClipPlayback a = new ClipPlayback(one, 0, 4, 10, null);
        ClipPlayback b = new ClipPlayback(two, 0, 4, 10, null);
        assertEquals(10f, a.sampleSecondHand(FpPart.RIGHT_ARM, 3).orElseThrow().pose().rotX());
        assertEquals(-30f, b.sampleSecondHand(FpPart.RIGHT_ARM, 3).orElseThrow().pose().rotX());
        assertEquals(-40f, b.sampleSecondHand(FpPart.ITEM, 3).orElseThrow().pose().rotX());
    }
    @Test void theSecondHandLeavesFromWhatItWasDoing() {
        ClipPlayback guard = new ClipPlayback(hands(Map.of(FpPart.RIGHT_ARM, eyes(10))), 0, 4, 10, null);
        ClipPlayback form = new ClipPlayback(hands(Map.of(FpPart.RIGHT_ARM, eyes(50), FpPart.LEFT_ARM, eyes(-30))), 5, 4, 10, guard);
        assertEquals(10f, form.sampleSecondHand(FpPart.RIGHT_ARM, 5).orElseThrow().pose().rotX(), 1e-4);
        assertEquals(-10f, form.sampleSecondHand(FpPart.RIGHT_ARM, 5.5).orElseThrow().pose().rotX(), 1e-4);
        ClipPlayback back = new ClipPlayback(guard.clip(), 10, 4, 10, form);
        assertEquals(-30f, back.sampleSecondHand(FpPart.RIGHT_ARM, 10).orElseThrow().pose().rotX(), 1e-4);
    }
    @Test void tellsHowFarIntoTheDrawingItIs() {
        ClipPlayback p = new ClipPlayback(C, 100, 3, 8, null);
        assertEquals(4f, p.drawnTick(103), 1e-4); assertEquals(0f, p.drawnTick(99), 1e-4); assertEquals(10f, p.drawnTick(120), 1e-4);
    }
}
