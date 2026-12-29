package dev.doomforge.twinblades.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.Ease;
import dev.doomforge.anim.core.Keyframe;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.anim.core.Mode;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Track;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** In the model's pixels: x to the player's left, y down, z backwards. */
class BladeReachTest {
    private static ClipPlayback playing(Map<Part, Track> parts) {
        return new ClipPlayback(new Clip(10, -1, Layer.FULL, false, parts, Map.of()), 0, -1, 10, null);
    }

    private static Track still(Mode mode, float x, float y, float z) {
        return new Track(mode, List.of(new Keyframe(0, new PartPose(x, y, z, 0, 0, 0), Ease.LINEAR)));
    }

    @Test void anArmThatHangsHoldsItsBladeForwardFromTheHand() {
        ClipPlayback p = playing(Map.of(Part.RIGHT_ARM, still(Mode.SET, 0, 0, 0)));
        double[] low = BladeReach.at(p, false, 5, 1, 0.4);
        double[] tip = BladeReach.at(p, false, 5, 1, 0.73);
        assertEquals(-6, low[0], 0.5);
        assertTrue(tip[2] < low[2] - 3 && tip[2] < -8, "it points forward: " + tip[2]);
        assertEquals(12, tip[1], 3);
    }

    @Test void aPointOfAnyWeaponGoesWithTheHandAsThatOfASword() {
        ClipPlayback p = playing(Map.of(Part.RIGHT_ARM, still(Mode.SET, -60, 20, 10), Part.RIGHT_ITEM, still(Mode.ADD, 30, 0, 0)));
        assertArrayEquals(BladeReach.at(p, false, 5, 1, 0.73), BladeReach.at(p, false, 5, 1, BladeReach.held(0.73)), 1e-9);
    }

    @Test void theLeftBladeIsTheMirrorOfTheRightOne() {
        ClipPlayback p = playing(Map.of(Part.RIGHT_ARM, still(Mode.SET, -60, 20, 10), Part.LEFT_ARM, still(Mode.SET, -60, -20, -10),
                Part.RIGHT_ITEM, still(Mode.ADD, 30, 0, 0), Part.LEFT_ITEM, still(Mode.ADD, 30, 0, 0)));
        double[] right = BladeReach.at(p, false, 5, 1, 0.73);
        double[] left = BladeReach.at(p, true, 5, 1, 0.73);
        assertEquals(right[0], -left[0], 1e-6);
        assertEquals(right[1], left[1], 1e-6);
        assertEquals(right[2], left[2], 1e-6);
    }

    @Test void theHipsCarryTheBladeAsFarAsTheClipOwnsThem() {
        ClipPlayback p = playing(Map.of(Part.RIGHT_ARM, still(Mode.SET, 0, 0, 0), Part.ROOT, still(Mode.ADD, 0, 180, 0)));
        double[] still = BladeReach.at(p, false, 5, 0, 0.73);
        double[] turned = BladeReach.at(p, false, 5, 1, 0.73);
        assertEquals(-still[0], turned[0], 1e-4);
        assertEquals(-still[2], turned[2], 1e-4);
    }

    @Test void theWristTurnsTheBladeAboutTheFist() {
        ClipPlayback bent = playing(Map.of(Part.RIGHT_ARM, still(Mode.SET, 0, 0, 0), Part.RIGHT_ITEM, still(Mode.ADD, 60, 0, 0)));
        ClipPlayback plain = playing(Map.of(Part.RIGHT_ARM, still(Mode.SET, 0, 0, 0)));
        double[] fist = {-6, 2 + 4 + 4.5, 0};
        assertEquals(away(BladeReach.at(plain, false, 5, 1, 0.73), fist), away(BladeReach.at(bent, false, 5, 1, 0.73), fist), 1e-6);
        assertTrue(BladeReach.at(bent, false, 5, 1, 0.73)[1] > BladeReach.at(plain, false, 5, 1, 0.73)[1] + 3, "bent it points further down");
    }

    private static double away(double[] a, double[] b) {
        return Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2));
    }
}
