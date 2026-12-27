package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.core.Heading;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Where the grip of the weapon is in the hand, in first person. {@link FirstPersonCombat} turns the weapon about the point
 * that the arm turns about too, which is not the grip: a clip that turns it far has to bring it back with an offset.
 * Everything is in blocks from that point, before the arm moves, and for a right hand.
 */
class FirstPersonGripTest {
    private static final double PIXEL = 1.0 / 16;
    /** The end of the arm of ItemInHandRenderer.renderPlayerArm, as in tools/player_clips.py. */
    private static final double[] FIST = {0.16, -0.01, -0.315};
    /** The grip of a weapon with no clip, halfway up the forearm. The handles of all of them go through here. */
    private static final double[] GRIP = {0.07, -0.14, -0.055};
    /** Half the thickness of the arm, from corner to corner, and of the handle. */
    private static final double APART = 0.25;
    private static final double IN_THE_FIST = 0.06;

    static Stream<String> clips() throws Exception {
        Path folder = Path.of(FirstPersonGripTest.class.getResource("/assets/doomforge/player_animations/roll_hit.json").toURI()).getParent();
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(f -> "doomforge:" + f.getFileName().toString().replace(".json", "")).sorted().toList().stream();
        }
    }

    /** It may be held anywhere from where it is with no clip, halfway up the forearm, to the fist. */
    @ParameterizedTest @MethodSource("clips")
    void theGripStaysInTheHand(String id) throws Exception {
        Clip clip = SwordClipsTest.clip(id);
        for (FpPart part : List.of(FpPart.ITEM, FpPart.LEFT_ITEM)) {
            if (!clip.firstPerson().containsKey(part)) {
                continue;
            }
            for (float tick = 0; tick <= clip.lengthTicks(); tick += 0.125f) {
                double apart = fromForearm(grip(clip, part, tick));
                assertTrue(apart < APART, id + " " + part + " at " + tick + ": " + apart);
            }
        }
    }

    /** With the forearm across the view, the fist is what is seen: the weapon comes out of it. */
    @ParameterizedTest @EnumSource
    void aRollHoldsTheWeaponInTheFist(Heading heading) throws Exception {
        Clip clip = SwordClipsTest.clip(MobilityClips.roll(heading));
        for (float tick = 1; tick <= 6; tick += 0.125f) {
            double apart = distance(grip(clip, FpPart.ITEM, tick), FIST);
            assertTrue(apart < IN_THE_FIST, heading + " at " + tick + ": " + apart);
        }
    }

    /**
     * What makes one point enough for every weapon. The numbers are the height, the depth and the size of each
     * "firstperson_righthand"; all of them turn by 0, -90, 25 and lie 1.13 pixels to the right.
     */
    @ParameterizedTest @CsvSource({"handheld,3.2,1.13,0.68", "veiled_needle,3.6,1.2,0.75", "last_blade,4.7,1.6,0.95",
            "oath,4.7,1.6,0.95", "vesperite_greatsword,5.71,2.04,1.15", "anvilbreaker,5.9,2.1,1.2"})
    void everyWeaponIsHeldInTheSamePlace(String weapon, double up, double back, double size) {
        Rot turn = Rot.ofDegrees(0, -90, 0).times(Rot.ofDegrees(0, 0, 25));
        double nearest = Double.POSITIVE_INFINITY;
        // The handle goes from the lower left corner of the picture towards the opposite one.
        for (double pixel = 1; pixel <= 3.5; pixel += 0.25) {
            double corner = (pixel * PIXEL - 0.5) * size;
            double[] v = turn.apply(corner, corner, 0);
            nearest = Math.min(nearest, distance(new double[] {v[0] + 1.13 * PIXEL, v[1] + up * PIXEL, v[2] + back * PIXEL}, GRIP));
        }
        assertTrue(nearest < 0.03, weapon + ": " + nearest);
    }

    private static double[] grip(Clip clip, FpPart part, float tick) {
        PartPose pose = ClipSampler.sample(clip.firstPerson().get(part), tick);
        double[] v = Rot.ofDegrees(pose.rotX(), pose.rotY(), pose.rotZ()).apply(GRIP[0], GRIP[1], GRIP[2]);
        return new double[] {v[0] + pose.offX() * PIXEL, v[1] + pose.offY() * PIXEL, v[2] + pose.offZ() * PIXEL};
    }

    private static double fromForearm(double[] point) {
        double along = 0;
        double length = 0;
        double[] nearest = new double[3];
        for (int i = 0; i < 3; i++) {
            along += (point[i] - GRIP[i]) * (FIST[i] - GRIP[i]);
            length += (FIST[i] - GRIP[i]) * (FIST[i] - GRIP[i]);
        }
        for (int i = 0; i < 3; i++) {
            nearest[i] = GRIP[i] + (FIST[i] - GRIP[i]) * Math.clamp(along / length, 0, 1);
        }
        return distance(point, nearest);
    }

    private static double distance(double[] a, double[] b) {
        return Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2));
    }
}
