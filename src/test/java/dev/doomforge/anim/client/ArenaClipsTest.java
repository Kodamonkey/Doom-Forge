package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Quat;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.core.Move;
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
    static final double GROUND = 24;

    @ParameterizedTest @CsvSource({"doomforge:roll_forward,10,6,1", "doomforge:roll_back,10,6,1", "doomforge:roll_left,10,6,1",
            "doomforge:roll_right,10,6,1", "doomforge:dash_hit,11,3,1.5", "doomforge:roll_hit,10,3,2.5", "doomforge:slide_hit,10,2,1",
            "doomforge:launch,13,4,1", "doomforge:air_slash_1,7,3,1", "doomforge:air_slash_2,8,3,1", "doomforge:slam,12,4,1",
            "doomforge:wall_hit,9,3,1", "doomforge:silent_behind,9,4,1", "doomforge:silent_above,9,4,1", "doomforge:silent_ledge,9,4,1",
            "doomforge:silent_trail,9,4,1"})
    void ownTheBodyAndKeepTheTimesOfTheTable(String id, int length, int contact, float blend) throws Exception {
        Clip clip = SwordClipsTest.clip(id);
        assertEquals(Layer.FULL, clip.layer());
        assertEquals(length, clip.lengthTicks());
        assertEquals(contact, clip.contactTick());
        assertEquals(blend, clip.blendTicks());
        assertTrue(clip.firstPerson().keySet().containsAll(List.of(FpPart.RIGHT_ARM, FpPart.ITEM)));
    }

    /** While they walk, whoever strikes with these has the legs for walking. */
    @ParameterizedTest @CsvSource({"CHAIN,0,8,3", "CHAIN,1,8,3", "CHAIN,2,12,5", "ANSWER,0,9,2"})
    void thoseMadeWalkingKeepTheTimesOfTheTable(Move move, int place, int length, int contact) throws Exception {
        Clip clip = SwordClipsTest.clip(CombatClips.of(move, place));
        assertEquals(Layer.UPPER, clip.layer());
        assertEquals(length, clip.lengthTicks());
        assertEquals(contact, clip.contactTick());
        assertTrue(clip.firstPerson().keySet().containsAll(List.of(FpPart.RIGHT_ARM, FpPart.ITEM)));
    }

    /** Each cut of the combo takes the weapon from where the one before left it, and the last one ends on guard. */
    @Test void eachCutStartsWhereTheOneBeforeEnds() throws Exception {
        List<String> chain = List.of(CombatClips.READY, CombatClips.cut(0), CombatClips.cut(1), CombatClips.cut(2), CombatClips.READY);
        for (int i = 0; i + 1 < chain.size(); i++) {
            Clip from = SwordClipsTest.clip(chain.get(i));
            Clip to = SwordClipsTest.clip(chain.get(i + 1));
            for (Part part : List.of(Part.ROOT, Part.BODY, Part.RIGHT_ARM, Part.RIGHT_FOREARM, Part.RIGHT_ITEM, Part.LEFT_ARM, Part.LEFT_FOREARM)) {
                double apart = Quat.of(pose(from, part, from.lengthTicks())).from(Quat.of(pose(to, part, 0)));
                assertEquals(0, apart, 20, chain.get(i) + " to " + chain.get(i + 1) + ", " + part);
            }
        }
    }

    /** The hand on the edge, which is where it hangs 1.58 blocks over the feet and goes down as the body goes up. */
    @Test void theHandStaysOnTheEdge() throws Exception {
        for (String id : List.of(MobilityClips.LEDGE, MobilityClips.CLIMB_UP)) {
            Clip clip = SwordClipsTest.clip(id);
            double until = id.equals(MobilityClips.LEDGE) ? clip.lengthTicks() : 3.25;
            for (float tick = 0; tick <= until; tick += 0.25f) {
                double edge = GROUND - 1.58 * 16 / 0.9375 + (id.equals(MobilityClips.LEDGE) ? 0 : 1.58 * 16 / 0.9375 * tick / 5);
                double[] fist = BodyPoints.fist(clip, true, tick);
                assertEquals(edge, fist[1], 1, id + " at " + tick);
                assertTrue(fist[2] < -3.8 && fist[2] > -7, id + " at " + tick + ": " + fist[2]);
            }
        }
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
        for (String id : List.of(CombatClips.DASH_HIT, CombatClips.ROLL_HIT, CombatClips.LAUNCH, CombatClips.cut(0), CombatClips.cut(1), CombatClips.cut(2))) {
            Clip clip = SwordClipsTest.clip(id);
            int contact = clip.contactTick();
            double[] planted = foot(clip, contact, -1);
            for (float tick = 0; tick <= clip.lengthTicks(); tick += 0.25f) {
                double[] right = foot(clip, tick, -1);
                double lowest = Math.max(right[1], foot(clip, tick, 1)[1]);
                assertTrue(lowest < GROUND + 1 && lowest > GROUND - 1.2, id + " " + tick + ": " + lowest);
                if (tick >= contact && tick <= 6) {
                    assertTrue(Math.hypot(right[0] - planted[0], right[2] - planted[2]) <= 0.6, id + " slides at " + tick);
                }
            }
        }
    }

    /** The middle of a sole, with the height of its lowest corner, in the model's pixels, which grow downwards. */
    static double[] foot(Function<Part, PartPose> pose, int side) {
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

    static double[] foot(Clip clip, float tick, int side) {
        return foot(part -> pose(clip, part, tick), side);
    }

    private static Rot turn(PartPose p) {
        return Rot.ofDegrees(p.rotX(), p.rotY(), p.rotZ());
    }

    private static PartPose pose(Clip clip, Part part, float tick) {
        return ClipSampler.sample(clip.parts().get(part), tick);
    }
}
