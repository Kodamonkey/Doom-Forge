package dev.doomforge.anim.core;

import static org.junit.jupiter.api.Assertions.*;

import dev.doomforge.twinblades.core.BladeReach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** How the strikes of the new core are drawn: nucleo-cuerpo.md, 3 and 5. */
class StrikeShapeTest {
    private static final double STEP = 0.05;

    private static PartPose pose(Clip clip, Part part, double tick) {
        Track track = clip.parts().get(part);
        return track == null ? PartPose.ZERO : ClipSampler.sample(track, (float) tick);
    }

    /** From the grip to the point: x to the left, y down, z backwards. */
    private static double[] blade(Clip clip, double tick) {
        double[] a = BladeReach.pose(clip, false, (float) tick, 0.3);
        double[] b = BladeReach.pose(clip, false, (float) tick, 0.95);
        double[] way = {b[0] - a[0], b[1] - a[1], b[2] - a[2]};
        double length = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]);
        return new double[] {way[0] / length, way[1] / length, way[2] / length};
    }

    private static double apart(double[] a, double[] b) {
        return Math.toDegrees(Math.acos(Math.clamp(a[0] * b[0] + a[1] * b[1] + a[2] * b[2], -1, 1)));
    }

    /** @param up where the blade points when it lands, in degrees over straight ahead: a thrust goes up to the chest */
    @ParameterizedTest @CsvSource({"sword_cut_1,0", "sword_cut_2,0", "sword_cut_3,0", "sword_answer,0", "dash_hit,0", "roll_hit,22", "launch,0",
            "air_slash_1,0", "air_slash_2,0", "slam,0", "silent_behind,22", "silent_trail,0"})
    void atTheContactItPointsWhereItHits(String name, double up) {
        Clip clip = Skeleton.of(name).clip();
        double[] ahead = {0, -Math.sin(Math.toRadians(up)), -Math.cos(Math.toRadians(up))};
        assertTrue(apart(blade(clip, clip.contactTick()), ahead) <= 10.5, name + " " + apart(blade(clip, clip.contactTick()), ahead));
    }

    /** From a hundred degrees before, and fifty or more past it. A thrust comes along its own line. */
    @ParameterizedTest @ValueSource(strings = {"sword_cut_1", "sword_cut_2", "sword_cut_3", "sword_answer", "dash_hit", "launch", "air_slash_1",
            "air_slash_2", "slam", "silent_trail"})
    void aCutComesFromFarAndGoesOn(String name) {
        Clip clip = Skeleton.of(name).clip();
        double[] lands = blade(clip, clip.contactTick());
        double before = 0;
        double after = 0;
        for (double t = 0; t <= clip.lengthTicks(); t += STEP) {
            double far = apart(blade(clip, t), lands);
            if (t < clip.contactTick()) before = Math.max(before, far);
            else after = Math.max(after, far);
        }
        assertTrue(before >= 100, name + " from " + before);
        assertTrue(after >= 45, name + " to " + after);
    }

    @ParameterizedTest @ValueSource(strings = {"sword_cut_1", "sword_cut_2", "sword_cut_3", "sword_answer", "dash_hit", "roll_hit", "launch",
            "slide_hit", "air_slash_1", "air_slash_2", "slam", "wall_hit", "silent_behind", "silent_trail"})
    void theArmLandsAlmostStraight(String name) {
        Clip clip = Skeleton.of(name).clip();
        double[] fore = Quat.of(pose(clip, Part.RIGHT_FOREARM, clip.contactTick())).apply(0, 1, 0);
        double fold = apart(fore, new double[] {0, 1, 0});
        assertTrue(fold >= 24 && fold <= 46, name + " " + fold);
    }

    /** A wrist goes ahead as far as a right angle, a little back, and a little to the sides. */
    @ParameterizedTest @ValueSource(strings = {"sword_cut_1", "sword_cut_2", "sword_cut_3", "sword_answer", "dash_hit", "roll_hit", "launch",
            "slide_hit", "air_slash_1", "air_slash_2", "slam", "wall_hit", "silent_behind", "silent_above", "silent_ledge", "silent_trail",
            "sword_ready", "sword_rest", "ledge", "climb_up", "vault"})
    void noWristBreaks(String name) {
        Clip clip = Skeleton.of(name).clip();
        for (double t = 0; t <= clip.lengthTicks(); t += STEP) {
            PartPose wrist = pose(clip, Part.RIGHT_ITEM, t);
            assertTrue(wrist.rotX() >= -40 && wrist.rotX() <= 126 && Math.abs(wrist.rotY()) <= 46 && Math.abs(wrist.rotZ()) <= 55, name + " at " + t + ": " + wrist);
        }
    }

    /** Measure 19: an arm does not go round faster than this in any part of a gesture, also where a hand lets go of the stone. */
    @ParameterizedTest @ValueSource(strings = {"sword_cut_1", "sword_cut_2", "sword_cut_3", "sword_answer", "dash_hit", "roll_hit", "launch",
            "slide_hit", "air_slash_1", "air_slash_2", "slam", "wall_hit", "silent_behind", "silent_above", "silent_ledge", "silent_trail",
            "sword_ready", "sword_rest", "ledge", "climb_up", "vault"})
    void noJointSpins(String name) {
        Clip clip = Skeleton.of(name).clip();
        for (Part part : clip.parts().keySet()) {
            for (double t = 0; t + 0.25 <= clip.lengthTicks(); t += 0.25) {
                double speed = Quat.of(pose(clip, part, t)).from(Quat.of(pose(clip, part, t + 0.25))) / 0.25;
                assertTrue(speed <= 300, name + " " + part + " at " + t + ": " + speed);
            }
        }
    }

    /** The hips go first and the wrist last: a tick before the contact they have done more of their way. */
    @ParameterizedTest @ValueSource(strings = {"sword_cut_1", "sword_cut_2", "sword_cut_3", "dash_hit", "roll_hit", "launch", "slam", "air_slash_1", "air_slash_2"})
    void itGoesLikeAWhip(String name) {
        Clip clip = Skeleton.of(name).clip();
        double hips = left(clip, Part.ROOT);
        double wrist = left(clip, Part.RIGHT_ITEM);
        assertTrue(hips < wrist, name + ": the hips have " + hips + " to go and the wrist " + wrist);
    }

    /** What is left of the way at that moment, of the furthest that the part was before. */
    private static double left(Clip clip, Part part) {
        Quat lands = Quat.of(pose(clip, part, clip.contactTick()));
        double most = 0;
        for (double t = 0; t <= clip.contactTick(); t += STEP) most = Math.max(most, Quat.of(pose(clip, part, t)).from(lands));
        return Quat.of(pose(clip, part, clip.contactTick() - 0.75)).from(lands) / most;
    }
}
