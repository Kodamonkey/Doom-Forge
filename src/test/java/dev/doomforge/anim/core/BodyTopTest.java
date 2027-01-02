package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BodyTopTest {
    private static Track still(Part part, PartPose pose) { return new Track(part.defaultMode(), List.of(new Keyframe(0, pose, Ease.LINEAR))); }

    private static HalfMix playing(Map<Part, Track> parts) {
        HalfMix mix = new HalfMix();
        mix.play(BodyHalf.FEET, new ClipPlayback(new Clip(20, -1, Layer.FULL, true, parts, Map.of()), 0, -1, 20, null), false, 1, 0, 0);
        return mix;
    }

    @Test void somebodyStandingIsAsTallAsEver() { assertEquals(0, BodyTop.sunk(new HalfMix(), 5, 0), 1e-9); }

    @Test void itGoesDownWithTheHips() {
        assertEquals(6, BodyTop.sunk(playing(Map.of(Part.ROOT, still(Part.ROOT, new PartPose(0, 0, 0, 0, 6, 0)))), 5, 0), 1e-3);
    }

    /** From the waist to the middle of the head there are sixteen pixels. */
    @Test void itGoesDownLeaningBack() {
        assertEquals(8, BodyTop.sunk(playing(Map.of(Part.ROOT, still(Part.ROOT, new PartPose(-60, 0, 0, 0, 0, 0)))), 5, 0), 1e-3);
        assertEquals(8, BodyTop.sunk(playing(Map.of(Part.ROOT, still(Part.ROOT, new PartPose(-40, 0, 0, 0, 0, 0)),
                Part.BODY, still(Part.BODY, new PartPose(-20, 0, 0, 0, 0, 0)))), 5, 0), 1e-3);
    }

    @Test void onTipToeItIsNoTaller() {
        assertEquals(0, BodyTop.sunk(playing(Map.of(Part.ROOT, still(Part.ROOT, new PartPose(0, 0, 0, 0, -2, 0)))), 5, 0), 1e-9);
    }
}
