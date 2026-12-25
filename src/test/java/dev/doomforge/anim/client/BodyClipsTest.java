package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.anim.core.Track;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Heading;
import dev.doomforge.mobility.core.MobilityTuning;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The shipped clips move the body as one would: feet on the ground, one hit into the next. */
class BodyClipsTest {
    private static final double GROUND = 24;

    @Test void dashesOwnTheBodyAndLastAsLongAsTheDash() throws Exception {
        int push = MobilityTuning.defaults().dashTicks();
        for (Heading heading : Heading.values()) {
            Clip clip = SwordClipsTest.clip(MobilityClips.dash(heading));
            assertEquals(Layer.FULL, clip.layer());
            assertEquals(push, clip.contactTick());
            assertEquals(MobilityClips.dashDuration(push), clip.lengthTicks());
        }
    }

    @Test void jumpAndLandingOwnTheBody() throws Exception {
        assertEquals(Layer.FULL, SwordClipsTest.clip(MobilityClips.DOUBLE_JUMP).layer());
        assertEquals(Layer.FULL, SwordClipsTest.clip(MobilityClips.HARD_LANDING).layer());
    }

    @Test void leapsAndTheGlideOwnTheBody() throws Exception {
        assertEquals(Layer.FULL, SwordClipsTest.clip(MobilityClips.DASH_JUMP).layer());
        for (Heading heading : Heading.values()) {
            assertEquals(Layer.FULL, SwordClipsTest.clip(MobilityClips.wallJump(heading)).layer());
            assertTrue(MobilityClips.isLeap(MobilityClips.wallJump(heading)));
        }
        Clip glide = SwordClipsTest.clip(MobilityClips.GLIDE);
        assertEquals(Layer.FULL, glide.layer());
        assertTrue(glide.loop());
        for (Part part : Part.values()) {
            assertEquals(0, distance(pose(glide, part, glide.loopFrom()), pose(glide, part, glide.lengthTicks())), 0.01,
                    "the loop closes: " + part);
        }
    }

    @Test void eachHitStartsWhereTheOneBeforeEnds() throws Exception {
        for (int hit = 0; hit < 2; hit++) {
            Clip from = SwordClipsTest.clip(CombatClips.hit(hit));
            Clip to = SwordClipsTest.clip(CombatClips.hit(hit + 1));
            for (Part part : Part.values()) {
                PartPose end = pose(from, part, from.lengthTicks());
                PartPose start = pose(to, part, 0);
                assertEquals(0, distance(end, start), 0.5, hit + " " + part);
            }
        }
    }

    @Test void feetNeitherSinkNorFloat() throws Exception {
        for (String id : List.of(CombatClips.hit(0), CombatClips.hit(1), CombatClips.hit(2), MobilityClips.HARD_LANDING,
                MobilityClips.DASH_FORWARD, MobilityClips.DASH_BACK, MobilityClips.DASH_LEFT, MobilityClips.DASH_RIGHT)) {
            Clip clip = SwordClipsTest.clip(id);
            for (float tick = 0; tick <= clip.lengthTicks(); tick += 0.25f) {
                double right = sole(clip, tick, -1.9, Part.RIGHT_LEG, Part.RIGHT_SHIN);
                double left = sole(clip, tick, 1.9, Part.LEFT_LEG, Part.LEFT_SHIN);
                double lowest = Math.max(right, left);
                // A dash skims the ground.
                double floats = clip.layer() == Layer.FULL && !id.equals(MobilityClips.HARD_LANDING) ? 2 : 0.5;
                assertTrue(lowest < GROUND + 0.9 && lowest > GROUND - floats, id + " " + tick + ": " + lowest);
                double knee = Math.max(knee(clip, tick, -1.9, Part.RIGHT_LEG), knee(clip, tick, 1.9, Part.LEFT_LEG));
                assertTrue(knee < GROUND - 1.4, id + " " + tick + ": a knee at " + knee);
            }
        }
    }

    /** The model already keeps the head up when the hips turn: a clip that did it too would look away. */
    @Test void theClipsLeaveTheHeadToTheModel() throws Exception {
        for (int hit = 0; hit < 3; hit++) {
            assertFalse(SwordClipsTest.clip(CombatClips.hit(hit)).parts().containsKey(Part.HEAD));
        }
    }

    private static double knee(Clip clip, float tick, double hipX, Part leg) {
        PartPose root = pose(clip, Part.ROOT, tick);
        double[] v = turn(pose(clip, leg, tick)).apply(0, 6, 0);
        return turn(root).apply(v[0] + hipX, v[1], v[2])[1] + 12 + root.offY();
    }

    /** Height of the lowest edge of a sole, in the model's pixels, which grow downwards. */
    private static double sole(Clip clip, float tick, double hipX, Part leg, Part shin) {
        PartPose root = pose(clip, Part.ROOT, tick);
        PartPose thigh = pose(clip, leg, tick);
        double lowest = Double.NEGATIVE_INFINITY;
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                double[] v = turn(pose(clip, shin, tick)).apply(x, 6, z);
                v = turn(thigh).apply(v[0], v[1] + 6, v[2]);
                lowest = Math.max(lowest, turn(root).apply(v[0] + hipX, v[1], v[2])[1] + 12 + root.offY());
            }
        }
        return lowest;
    }

    private static Rot turn(PartPose p) {
        return Rot.ofDegrees(p.rotX(), p.rotY(), p.rotZ());
    }

    private static PartPose pose(Clip clip, Part part, float tick) {
        Track track = clip.parts().get(part);
        return track == null ? PartPose.ZERO : ClipSampler.sample(track, tick);
    }

    private static double distance(PartPose a, PartPose b) {
        return Math.abs(a.rotX() - b.rotX()) + Math.abs(a.rotY() - b.rotY()) + Math.abs(a.rotZ() - b.rotZ())
                + Math.abs(a.offX() - b.offX()) + Math.abs(a.offY() - b.offY()) + Math.abs(a.offZ() - b.offZ());
    }
}
