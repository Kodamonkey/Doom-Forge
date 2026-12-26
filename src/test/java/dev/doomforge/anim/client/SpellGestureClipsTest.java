package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipParser;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.Joint;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.anim.core.Track;
import dev.doomforge.sorcery.core.SorceryTuning;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The shipped gestures of the spells: complete, looping without a jump, and with the feet on the ground. */
class SpellGestureClipsTest {
    private static final SorceryTuning T = SorceryTuning.defaults();
    /** Pixels from the top of the head's neck to the ground, in the player model. */
    private static final double GROUND = 24;

    @ParameterizedTest
    @ValueSource(strings = {"bolt_charge", "bolt_cast", "aegis_cast", "repulsion_cast", "farness_charge",
        "farness_cast", "convergence_charge", "convergence_cast"})
    void movesTheWholeBodyAndTheHand(String name) throws Exception {
        Clip clip = read(name);
        assertTrue(clip.gesture());
        assertEquals(name.endsWith("_charge"), clip.loop());
        for (Part part : Part.values()) {
            if (part == Part.RIGHT_ITEM || part == Part.LEFT_ITEM) continue; // The weapon stays as it is held.
            assertTrue(clip.parts().containsKey(part), name + " " + part);
        }
        for (FpPart part : FpPart.values()) {
            if (part == FpPart.ITEM || part == FpPart.LEFT_ITEM || part == FpPart.LEFT_ARM) continue;
            assertTrue(clip.firstPerson().containsKey(part), name + " " + part);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"bolt_charge", "farness_charge", "convergence_charge"})
    void loopsComeBackToThePoseTheyLeft(String name) throws Exception {
        Clip clip = read(name);
        List<Track> all = new ArrayList<>(clip.parts().values());
        all.addAll(clip.firstPerson().values());
        for (Track track : all) {
            assertEquals(ClipSampler.sample(track, clip.loopFrom()), ClipSampler.sample(track, clip.lengthTicks()), name);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"bolt_charge", "bolt_cast", "aegis_cast", "repulsion_cast", "farness_charge",
        "farness_cast", "convergence_charge", "convergence_cast"})
    void theFeetNeitherFloatNorSink(String name) throws Exception {
        Clip clip = read(name);
        for (float tick = 0; tick <= clip.lengthTicks(); tick += 0.25f) {
            double right = sole(clip, Part.RIGHT_LEG, Part.RIGHT_SHIN, -1.9f, tick);
            double left = sole(clip, Part.LEFT_LEG, Part.LEFT_SHIN, 1.9f, tick);
            // One foot carries the weight; the other may be a little off the ground while it moves.
            assertEquals(GROUND, Math.max(right, left), 0.6, name + " at " + tick);
            assertTrue(Math.min(right, left) > GROUND - 1, name + " at " + tick + ": " + right + ", " + left);
        }
    }

    /** A back leg folded behind looks like standing on one foot: a braced one is stretched, heel barely up. */
    @ParameterizedTest
    @ValueSource(strings = {"bolt_charge", "farness_charge", "convergence_charge"})
    void theBackLegHoldsTheBodyWhileCharging(String name) throws Exception {
        Clip clip = read(name);
        for (float tick = clip.loopFrom(); tick <= clip.lengthTicks(); tick += 1) {
            float tilt = pose(clip, Part.RIGHT_LEG, tick).rotX() + pose(clip, Part.RIGHT_SHIN, tick).rotX();
            assertTrue(tilt < 50, name + " at " + tick + ": " + tilt);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"bolt_charge", "farness_charge", "convergence_charge"})
    void theHandDoesNotJumpOnceRaised(String name) throws Exception {
        Clip clip = read(name);
        Track arm = clip.firstPerson().get(FpPart.RIGHT_ARM);
        for (float tick = 6; tick < clip.lengthTicks(); tick++) {
            PartPose a = ClipSampler.sample(arm, tick), b = ClipSampler.sample(arm, tick + 1);
            assertTrue(Math.hypot(b.offX() - a.offX(), b.offY() - a.offY()) < 0.6, name + " at " + tick);
        }
    }

    @Test void theyLastAsLongAsWhatTheyShow() throws Exception {
        assertEquals(T.aegisTicks(), read("aegis_cast").lengthTicks());
        assertTrue(read("convergence_cast").lengthTicks() >= 15);
        // The lights fuse and stop growing within the entry, not in the part that repeats.
        assertTrue(read("convergence_charge").loopFrom() >= T.convergence().fullTicks());
    }

    @Test void theTwoFingersOpenThenCloseWhenTheLightsFuse() throws Exception {
        Clip clip = read("convergence_charge");
        int fuse = T.convergence().fuseTicks();
        assertTrue(finger(clip, FpPart.MIDDLE, fuse / 2f - 1).rotX() > 60, "folded at first");
        assertTrue(finger(clip, FpPart.INDEX, fuse * 0.8f).rotZ() + finger(clip, FpPart.MIDDLE, fuse * 0.8f).rotZ() > 20);
        assertTrue(finger(clip, FpPart.INDEX, fuse).rotZ() + finger(clip, FpPart.MIDDLE, fuse).rotZ() <= 0);
    }

    private static PartPose finger(Clip clip, FpPart part, float tick) {
        return ClipSampler.sample(clip.firstPerson().get(part), tick);
    }

    /** Height of the lowest corner of a foot, with the joints that the player model uses. */
    private static double sole(Clip clip, Part leg, Part shin, float hipX, float tick) {
        PartPose root = pose(clip, Part.ROOT, tick);
        PartPose upper = pose(clip, leg, tick);
        PartPose lower = pose(clip, shin, tick);
        Joint hip = new Joint(hipX, 12, 0, rot(upper)).carried(rot(root), 0, 12, 0)
                .shifted(root.offX(), root.offY(), root.offZ());
        double[] knee = hip.rot().apply(0, 6, 0);
        Rot foot = hip.rot().times(rot(lower));
        double lowest = Double.NEGATIVE_INFINITY;
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) lowest = Math.max(lowest, foot.apply(x, 6, z)[1]);
        }
        return hip.y() + knee[1] + lowest;
    }

    private static PartPose pose(Clip clip, Part part, float tick) {
        return ClipSampler.sample(clip.parts().get(part), tick);
    }

    private static Rot rot(PartPose p) {
        return Rot.ofDegrees(p.rotX(), p.rotY(), p.rotZ());
    }

    @SuppressWarnings("unchecked")
    private static Clip read(String name) throws Exception {
        String path = "/assets/doomforge/player_animations/" + name + ".json";
        try (InputStream in = SpellGestureClipsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            Object tree = PlainJson.of(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
            return ClipParser.parse((Map<String, ?>) tree);
        }
    }
}
