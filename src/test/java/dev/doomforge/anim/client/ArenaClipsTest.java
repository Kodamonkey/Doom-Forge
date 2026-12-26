package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Heading;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** The shipped clips of the new core: the roll and what comes out of it and of the dash. */
class ArenaClipsTest {
    private static final double GROUND = 24;

    @ParameterizedTest @CsvSource({"doomforge:roll_forward,10,6,1", "doomforge:roll_back,10,6,1", "doomforge:roll_left,10,6,1",
            "doomforge:roll_right,10,6,1", "doomforge:dash_hit,11,3,1.5", "doomforge:roll_hit,10,3,2.5"})
    void ownTheBodyAndKeepTheTimesOfTheTable(String id, int length, int contact, float blend) throws Exception {
        Clip clip = SwordClipsTest.clip(id);
        assertEquals(Layer.FULL, clip.layer());
        assertEquals(length, clip.lengthTicks());
        assertEquals(contact, clip.contactTick());
        assertEquals(blend, clip.blendTicks());
        assertTrue(clip.firstPerson().keySet().containsAll(List.of(FpPart.RIGHT_ARM, FpPart.ITEM)));
    }

    /** Once around, always the same way, with the head, and by the contact the turn is written as what is left of it. */
    @ParameterizedTest @EnumSource
    void aRollGoesOnceAround(Heading heading) throws Exception {
        Clip clip = SwordClipsTest.clip(MobilityClips.roll(heading));
        int way = heading == Heading.BACK ? -1 : 1;
        float before = Float.NEGATIVE_INFINITY;
        for (float tick = 0; tick <= 6; tick += 0.25f) {
            float turned = way * pose(clip, Part.ROOT, tick).rotX();
            assertTrue(turned > before, heading + " at " + tick);
            before = turned;
            assertEquals(pose(clip, Part.ROOT, tick).rotY(), pose(clip, Part.HEAD, tick).rotY(), 0.1);
        }
        assertEquals(338, before, 0.5);
        for (Part part : List.of(Part.ROOT, Part.HEAD)) {
            assertEquals(0, Math.IEEEremainder(pose(clip, part, 6).rotX() - pose(clip, part, 6.01f).rotX(), 360), 0.5);
            assertTrue(Math.abs(pose(clip, part, 6.01f).rotX()) < 90);
            assertEquals(0, pose(clip, part, 10).rotX(), 0.1);
        }
    }

    @Test void theSideRollsFaceWhereTheyGo() throws Exception {
        assertEquals(90, pose(SwordClipsTest.clip(MobilityClips.ROLL_RIGHT), Part.ROOT, 3).rotY(), 0.1);
        assertEquals(-90, pose(SwordClipsTest.clip(MobilityClips.ROLL_LEFT), Part.ROOT, 3).rotY(), 0.1);
    }

    @Test void theFeetOfTheHitsNeitherSinkNorSlide() throws Exception {
        for (String id : List.of(CombatClips.DASH_HIT, CombatClips.ROLL_HIT)) {
            Clip clip = SwordClipsTest.clip(id);
            double[] planted = foot(clip, 3, -1);
            for (float tick = 0; tick <= clip.lengthTicks(); tick += 0.25f) {
                double[] right = foot(clip, tick, -1);
                double lowest = Math.max(right[1], foot(clip, tick, 1)[1]);
                assertTrue(lowest < GROUND + 1 && lowest > GROUND - 1.2, id + " " + tick + ": " + lowest);
                if (tick >= 3 && tick <= 6) {
                    assertTrue(Math.hypot(right[0] - planted[0], right[2] - planted[2]) <= 0.6, id + " slides at " + tick);
                }
            }
        }
    }

    /** The strike of a roll starts with the body upside down, and its legs come round over the floor and not through it. */
    @ParameterizedTest @EnumSource
    void theFeetDoNotSinkBetweenTheRollAndItsStrike(Heading heading) throws Exception {
        ClipPlayback roll = new ClipPlayback(SwordClipsTest.clip(MobilityClips.roll(heading)), 0, 6, 10, null).unwinding();
        ClipPlayback strike = new ClipPlayback(SwordClipsTest.clip(CombatClips.ROLL_HIT), 3, 3, 10, roll).unwinding();
        for (double now = 3; now <= 6; now += 0.125) {
            double at = now;
            for (int side = -1; side <= 1; side += 2) {
                double low = foot(part -> strike.sample(part, at).orElseThrow().pose(), side)[1];
                assertTrue(low <= GROUND + 1, heading + " " + (at - 3) + ": " + (low - GROUND));
            }
        }
    }

    /** The middle of a sole, with the height of its lowest corner, in the model's pixels, which grow downwards. */
    private static double[] foot(Function<Part, PartPose> pose, int side) {
        PartPose root = pose.apply(Part.ROOT);
        Rot hips = turn(root);
        Rot thigh = turn(pose.apply(side < 0 ? Part.RIGHT_LEG : Part.LEFT_LEG));
        Rot shin = turn(pose.apply(side < 0 ? Part.RIGHT_SHIN : Part.LEFT_SHIN));
        double[] middle = {0, Double.NEGATIVE_INFINITY, 0};
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                double[] v = shin.apply(x, 6, z);
                v = thigh.apply(v[0], v[1] + 6, v[2]);
                v = hips.apply(v[0] + 1.9 * side, v[1], v[2]);
                middle[0] += (v[0] + root.offX()) / 4;
                middle[1] = Math.max(middle[1], v[1] + 12 + root.offY());
                middle[2] += (v[2] + root.offZ()) / 4;
            }
        }
        return middle;
    }

    private static double[] foot(Clip clip, float tick, int side) {
        return foot(part -> pose(clip, part, tick), side);
    }

    private static Rot turn(PartPose p) {
        return Rot.ofDegrees(p.rotX(), p.rotY(), p.rotZ());
    }

    private static PartPose pose(Clip clip, Part part, float tick) {
        return ClipSampler.sample(clip.parts().get(part), tick);
    }
}
