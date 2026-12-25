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
    @Test void eachHandHasItsOwnArmAndTheSameFingers() {
        assertEquals(PartPose.ZERO, at(FpPart.RIGHT_ARM, 5).arm());
        assertEquals(3f, at(FpPart.LEFT_ARM, 5).arm().offX());
        assertEquals(5f, at(FpPart.LEFT_ARM, 5).get(FpPart.INDEX).rotX());
    }
}
