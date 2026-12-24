package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PartPoseTest {
    @Test void lerpMixes() { assertEquals(5f, PartPose.lerp(PartPose.ZERO, new PartPose(10, 0, 0, 0, 0, 0), 0.5f).rotX(), 1e-6); }
    @Test void mirrorNegatesYawRollAndSide() {
        assertEquals(new PartPose(10, -20, -30, -1, 2, 3), new PartPose(10, 20, 30, 1, 2, 3).mirrored());
        assertEquals(Part.LEFT_ARM, Part.RIGHT_ARM.mirror()); assertEquals(Part.HEAD, Part.HEAD.mirror());
    }
}
