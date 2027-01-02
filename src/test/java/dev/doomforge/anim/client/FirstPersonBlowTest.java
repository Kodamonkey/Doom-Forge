package dev.doomforge.anim.client;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.anim.BodyClips;
import dev.doomforge.anim.core.Clip;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.ClipSampler;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.HandView;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What a player sees of their own blows: a blade edge-on is a black line, and one at the edge of the view is not there. The
 * blade is put where {@link FirstPersonCombat} draws it, in blocks from the eyes: x right, y up, z towards the player.
 */
class FirstPersonBlowTest {
    private static final double PIXEL = 1.0 / 16;
    /** FirstPersonCombat holds the hand here. */
    private static final double[] HAND = {0.56, -0.52, -0.72};
    /** Minecraft draws the hand with 70 degrees from top to bottom, whatever the options say. */
    private static final double HALF_HEIGHT = Math.tan(Math.toRadians(35));
    private static final double HALF_WIDTH = HALF_HEIGHT * 16 / 9;
    /** How a weapon is turned in the hand; all of them are (FirstPersonGripTest). */
    private static final Rot HELD = Rot.ofDegrees(0, -90, 0).times(Rot.ofDegrees(0, 0, 25));

    /** Height, depth and size of its "firstperson_righthand", and the middle and the point of its blade on the picture, 0 to 1. */
    private record Weapon(double up, double back, double size, double middle, double point) {}

    private static final Weapon SWORD = new Weapon(3.2, 1.13, 0.68, 0.62, 0.95);
    private static final Weapon GREATSWORD = new Weapon(5.71, 2.04, 1.15, 0.62, 0.95);
    private static final Weapon DAGGER = new Weapon(3.2, 1.13, 0.68, 0.5, 0.7);

    /** The face of the blade at some moment, 1 if it is turned right to the eye, and a point of it on the screen, from -1 to 1. */
    private record Seen(double face, double x, double y) {}

    private static Seen see(Clip clip, boolean second, float tick, Weapon weapon, double along) {
        return see(pose(clip, second ? FpPart.LEFT_ARM : FpPart.RIGHT_ARM, tick), pose(clip, second ? FpPart.LEFT_ITEM : FpPart.ITEM, tick),
                second, weapon, along);
    }

    private static Seen see(PartPose arm, PartPose item, boolean second, Weapon weapon, double along) {
        double corner = (along - 0.5) * weapon.size;
        double[] v = HELD.apply(corner, corner, 0);
        v = moved(item, v[0] + 1.13 * PIXEL, v[1] + weapon.up * PIXEL, v[2] + weapon.back * PIXEL);
        v = moved(arm, v[0], v[1], v[2]);
        for (int i = 0; i < 3; i++) {
            v[i] += HAND[i];
        }
        double[] flat = HELD.apply(0, 0, 1);
        flat = turn(item).apply(flat[0], flat[1], flat[2]);
        flat = turn(arm).apply(flat[0], flat[1], flat[2]);
        double far = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        assertTrue(v[2] < -0.3, "in front of the eyes: " + v[2]);
        // A second hand is written as if it were a right one, and seen in a mirror.
        return new Seen(Math.abs(flat[0] * v[0] + flat[1] * v[1] + flat[2] * v[2]) / far,
                (second ? -1 : 1) * v[0] / -v[2] / HALF_WIDTH, v[1] / -v[2] / HALF_HEIGHT);
    }

    @ParameterizedTest @CsvSource({"sword_slash_1,false,3", "sword_slash_2,false,3", "sword_slash_3,false,5", "sword_critical,false,6",
            "dash_hit,false,3", "roll_hit,false,3", "launch,false,4", "air_slash_1,false,3", "air_slash_2,false,3", "slam,false,4",
            "sword_cut_1,false,3", "sword_cut_2,false,3", "sword_cut_3,false,5", "sword_answer,false,2", "slide_hit,false,2", "wall_hit,false,3",
            "silent_behind,false,4", "silent_above,false,4", "silent_ledge,false,4", "silent_trail,false,4", "twin_slash_1,false,2", "twin_slash_1,true,4", "twin_slash_2,false,2",
            "twin_slash_2,true,4", "twin_slash_3,false,3", "twin_slash_3,true,5"})
    void aBlowLandsWithItsBladeInTheMiddleOfTheViewAndItsFaceToTheEye(String name, boolean second, int contact) throws Exception {
        Clip clip = SwordClipsTest.clip("doomforge:" + name);
        if (!second) {
            assertEquals(contact, clip.contactTick());
        }
        for (Weapon weapon : name.startsWith("twin") ? List.of(DAGGER) : List.of(SWORD, GREATSWORD, DAGGER)) {
            Seen middle = see(clip, second, contact, weapon, weapon.middle);
            assertTrue(middle.face > 0.6, name + " edge-on: " + middle + " " + weapon);
            assertTrue(Math.abs(middle.x) < 0.35 && Math.abs(middle.y) < 0.45, name + " out of the middle: " + middle + " " + weapon);
        }
    }

    /** From the wind-up to the end of the follow-through. */
    @ParameterizedTest @CsvSource({"sword_slash_1,1,7", "sword_slash_2,1,7", "sword_slash_3,1,9", "sword_critical,1,11", "dash_hit,0.5,8",
            "roll_hit,0.5,7", "sword_bounce,0,6", "sword_answer,0,6"})
    void theBladeNeitherTurnsItsEdgeNorLeavesTheView(String name, float from, float to) throws Exception {
        Clip clip = SwordClipsTest.clip("doomforge:" + name);
        for (float tick = from; tick <= to; tick += 0.25f) {
            Seen middle = see(clip, false, tick, SWORD, SWORD.middle);
            assertTrue(middle.face > 0.5, name + " edge-on at " + tick + ": " + middle);
            assertTrue(Math.abs(middle.x) < 0.9 && Math.abs(middle.y) < 0.9, name + " out of the view at " + tick + ": " + middle);
        }
    }

    /** The arm is a loose piece that ends at the shoulder: its cut end stays out of the picture. */
    @ParameterizedTest @ValueSource(strings = {"sword_cut_1", "sword_cut_2", "sword_cut_3", "sword_answer", "dash_hit", "roll_hit", "slide_hit",
            "launch", "air_slash_1", "air_slash_2", "slam", "wall_hit", "silent_behind", "silent_above", "silent_ledge", "silent_trail"})
    void theEndOfTheArmIsNeverSeen(String name) throws Exception {
        Clip clip = SwordClipsTest.clip("doomforge:" + name);
        for (float tick = 0; tick <= clip.lengthTicks(); tick += 0.25f) {
            PartPose arm = pose(clip, FpPart.RIGHT_ARM, tick);
            for (int x = -3; x <= 1; x += 4) {
                for (int z = -2; z <= 2; z += 4) {
                    double[] v = ofTheArm(arm, x, -2, z);
                    boolean seen = v[2] < -0.05 && Math.abs(v[0] / v[2]) < HALF_WIDTH && Math.abs(v[1] / v[2]) < HALF_HEIGHT;
                    assertFalse(seen, name + " at " + tick);
                }
            }
        }
    }

    /** A place of the arm's own box, from the eyes: what FirstPersonCombat does to draw it, backwards. */
    private static double[] ofTheArm(PartPose arm, double x, double y, double z) {
        double[] v = Rot.ofDegrees(0, -135, 0).apply((x - 5) * PIXEL + 5.6, (y + 2) * PIXEL, z * PIXEL);
        v = Rot.ofDegrees(200, 0, 0).apply(v[0], v[1], v[2]);
        v = Rot.ofDegrees(0, 0, 120).apply(v[0], v[1], v[2]);
        v = Rot.ofDegrees(0, 45, 0).apply(v[0] - 1, v[1] + 3.6, v[2] + 3.5);
        v = moved(arm, v[0] + 0.08, v[1] - 0.08, v[2]);
        return new double[] {v[0] + HAND[0], v[1] + HAND[1], v[2] + HAND[2]};
    }

    /**
     * With the new core the hand goes to each blow from wherever the one before left it: none of it shows any more on the
     * contact, and on the way there the blade stays in front of the eyes.
     */
    @Test void aBlowCutIntoByAnotherStillLandsInTheMiddle() throws Exception {
        List<String> blows = List.of("sword_slash_1", "sword_slash_2", "sword_slash_3", "sword_critical", "dash_hit", "roll_hit", "sword_answer");
        for (String before : blows) {
            for (String after : blows) {
                Clip first = SwordClipsTest.clip("doomforge:" + before);
                Clip next = SwordClipsTest.clip("doomforge:" + after);
                for (int cut = 1; cut <= first.lengthTicks(); cut++) {
                    String which = before + " cut at " + cut + " by " + after;
                    HandView view = new HandView();
                    view.play(played(first, 0), BodyClips.blend("doomforge:" + before).ticks(first), 0);
                    view.play(played(next, cut), BodyClips.blend("doomforge:" + after).ticks(next), cut);
                    for (float tick = 0; tick <= next.contactTick(); tick += 0.25f) {
                        PartPose arm = view.of(FpPart.RIGHT_ARM, cut + tick).add();
                        PartPose item = view.of(FpPart.ITEM, cut + tick).add();
                        Seen point = see(arm, item, false, SWORD, SWORD.point);
                        if (tick == next.contactTick()) {
                            Seen drawn = see(next, false, tick, SWORD, SWORD.point);
                            assertEquals(drawn.x, point.x, 1e-3, which);
                            assertEquals(drawn.y, point.y, 1e-3, which);
                        }
                    }
                }
            }
        }
    }

    /** After the last strike of two blades they are crossed, and go through each other slowly enough to be followed. */
    @ParameterizedTest @ValueSource(strings = {"twin_slash_3", "sword_slash_3"})
    void twoBladesGoBackToTheirRestWithoutHaste(String name) throws Exception {
        Clip clip = SwordClipsTest.clip("doomforge:" + name);
        HandView view = new HandView();
        view.play(new ClipPlayback(clip, 0, 3, 8, null), 1.5f, 0); // As long as the daggers take.
        for (int now = 1; now < 6; now++) view.tick(now, true);
        Seen before = null;
        for (float tick = 6; tick <= 12; tick += 0.25f) {
            if (tick == (int) tick) view.tick(tick, true);
            Seen point = see(view.of(FpPart.RIGHT_ARM, tick).add(), view.of(FpPart.ITEM, tick).add(), false, DAGGER, DAGGER.point);
            if (before != null) {
                double went = Math.hypot(point.x - before.x, point.y - before.y) / 0.25;
                assertTrue(went < 0.65, "at " + tick + " it goes at " + went);
            }
            before = point;
        }
        assertTrue(view.still(12));
    }

    private static ClipPlayback played(Clip clip, int start) {
        return new ClipPlayback(clip, start, clip.contactTick(), clip.lengthTicks(), null);
    }

    /** Right to left, back, and from above down: the point goes from one side of the view to the other. */
    @Test void theChainCrossesTheView() throws Exception {
        assertCrosses("sword_slash_1", 1.75f, 4.5f, -1.2, 0);
        assertCrosses("sword_slash_2", 1.75f, 4.5f, 1.2, 0);
        assertCrosses("sword_slash_3", 3.5f, 6.5f, 0, -1.2);
        assertCrosses("dash_hit", 1.5f, 4.5f, -1.2, 0);
        assertCrosses("sword_critical", 4.75f, 7.5f, -1.2, 0);
    }

    /** @param x how much of the half of the view it covers at least, to the right if above 0; {@code y} upwards; 0 is any */
    private static void assertCrosses(String name, float from, float to, double x, double y) throws Exception {
        Clip clip = SwordClipsTest.clip("doomforge:" + name);
        Seen before = see(clip, false, from, SWORD, SWORD.point);
        Seen after = see(clip, false, to, SWORD, SWORD.point);
        assertTrue(x == 0 || (after.x - before.x) / x > 1 && after.x * before.x < 0, name + ": " + before + " to " + after);
        assertTrue(y == 0 || (after.y - before.y) / y > 1 && after.y * before.y < 0, name + ": " + before + " to " + after);
    }

    private static PartPose pose(Clip clip, FpPart part, float tick) {
        return ClipSampler.sample(clip.firstPerson().get(part), tick);
    }

    private static Rot turn(PartPose p) {
        return Rot.ofDegrees(p.rotX(), p.rotY(), p.rotZ());
    }

    private static double[] moved(PartPose p, double x, double y, double z) {
        double[] v = turn(p).apply(x, y, z);
        return new double[] {v[0] + p.offX() * PIXEL, v[1] + p.offY() * PIXEL, v[2] + p.offZ() * PIXEL};
    }
}
