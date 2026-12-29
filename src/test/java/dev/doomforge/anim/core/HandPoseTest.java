package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HandPoseTest {
    static final Track POINT = new Track(Mode.ADD, List.of(new Keyframe(0, new PartPose(5, 0, 12, 0, 0, 0), Ease.LINEAR)));
    static final Track LEFT = new Track(Mode.ADD, List.of(new Keyframe(0, new PartPose(0, 0, 0, 3, 0, 0), Ease.LINEAR)));
    static final Clip C = new Clip(10, -1, Layer.UPPER, false, Map.of(),
            Map.of(FpPart.INDEX, POINT, FpPart.LEFT_ARM, LEFT));

    static HandPose at(FpPart arm, double now) {
        return HandPose.at(new ClipPlayback(C, 0, 0, 10, null), arm, now);
    }

    @Test void aMovedFingerTakesTheClipsPoseWhole() {
        // Even at the start: the hand is still out of sight then, there is nothing to blend from.
        assertEquals(5f, at(FpPart.RIGHT_ARM, 0).get(FpPart.INDEX).rotX());
        assertEquals(12f, at(FpPart.RIGHT_ARM, 5).get(FpPart.INDEX).rotZ());
    }
    @Test void theOthersRestCurledMoreTowardsThePinky() {
        HandPose hand = at(FpPart.RIGHT_ARM, 5);
        float middle = hand.get(FpPart.MIDDLE).rotX(), ring = hand.get(FpPart.RING).rotX(), pinky = hand.get(FpPart.PINKY).rotX();
        assertTrue(0 < middle && middle < ring && ring < pinky && pinky < 45, middle + " " + ring + " " + pinky);
        assertEquals(PartPose.ZERO, hand.get(FpPart.WRIST));
    }
    /** From one gesture to the next: the fingers go to their rest and an arm that leaves keeps its pose. */
    @Test void aHandOnItsWayToAnotherGestureIsNeverNoHand() {
        Clip fist = new Clip(10, -1, Layer.UPPER, false, Map.of(), Map.of(FpPart.RIGHT_ARM, LEFT));
        HandView view = new HandView();
        view.play(new ClipPlayback(C, 0, 0, 10, null), 0, 0);
        assertEquals(5f, HandPose.at(view, FpPart.RIGHT_ARM, 0).get(FpPart.INDEX).rotX(), 1e-4, "whole at once");
        assertEquals(22f, HandPose.at(view, FpPart.RIGHT_ARM, 0).get(FpPart.MIDDLE).rotX(), 1e-4);
        view.play(new ClipPlayback(fist, 4, 0, 10, null), 2, 4);
        assertEquals(3f, HandPose.at(view, FpPart.LEFT_ARM, 5).arm().offX(), 1e-3);
        assertEquals((5f + 16f) / 2, HandPose.at(view, FpPart.RIGHT_ARM, 5).get(FpPart.INDEX).rotX(), 1e-3);
        assertEquals(16f, HandPose.at(view, FpPart.RIGHT_ARM, 6).get(FpPart.INDEX).rotX(), 1e-3);
        assertEquals(PartPose.ZERO, HandPose.at(view, FpPart.LEFT_ARM, 6).arm());
    }
    @Test void eachHandHasItsOwnArmAndTheSameFingers() {
        assertEquals(PartPose.ZERO, at(FpPart.RIGHT_ARM, 5).arm());
        assertEquals(3f, at(FpPart.LEFT_ARM, 5).arm().offX());
        assertEquals(5f, at(FpPart.LEFT_ARM, 5).get(FpPart.INDEX).rotX());
    }
}
