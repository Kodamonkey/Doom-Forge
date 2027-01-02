package dev.doomforge.anim.core;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Where a clip puts the feet and the waist of somebody who stands still, as {@code AnimatedPlayerModel} draws it once
 * it has blended in. In pixels of the model: y grows downwards and the floor is at {@link #FLOOR}.
 */
final class Skeleton {
    static final double FLOOR = 24;
    private static final double WAIST = 12;
    private static final double HIP = 1.9;
    /** From the hip to the knee, and from there to the sole. */
    private static final double HALF_LEG = 6;
    /** Half of a sole, on both sides. */
    private static final double SOLE = 2;
    private static final double HALF_CHEST = 4;

    private final Clip clip;

    Skeleton(Clip clip) { this.clip = clip; }

    /** One of those that the game carries. */
    static Skeleton of(String name) {
        Path file = Path.of("src/main/resources/assets/doomforge/player_animations", name + ".json");
        try {
            return new Skeleton(ClipParser.parse(TestJson.parse(Files.readString(file))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (ClipFormatException e) {
            throw new IllegalArgumentException(name, e);
        }
    }

    Clip clip() { return clip; }

    int length() { return clip.lengthTicks(); }

    /** The middle of a sole. */
    double[] sole(boolean right, double tick) { return sole(right, tick, 0, 0); }

    /** The lowest corner of a sole is on the floor, or in it. */
    boolean planted(boolean right, double tick) {
        for (double x : new double[] {-SOLE, SOLE}) {
            for (double z : new double[] {-SOLE, SOLE}) {
                if (sole(right, tick, x, z)[1] >= FLOOR) return true;
            }
        }
        return false;
    }

    private double[] sole(boolean right, double tick, double x, double z) {
        PartPose leg = pose(right ? Part.RIGHT_LEG : Part.LEFT_LEG, tick);
        PartPose shin = pose(right ? Part.RIGHT_SHIN : Part.LEFT_SHIN, tick);
        double[] fromKnee = rot(shin).apply(x, HALF_LEG, z);
        double[] fromHip = rot(leg).apply(fromKnee[0], fromKnee[1] + HALF_LEG, fromKnee[2]);
        PartPose root = pose(Part.ROOT, tick);
        double[] at = rot(root).apply((right ? -HIP : HIP) + leg.offX() + fromHip[0], leg.offY() + fromHip[1],
                leg.offZ() + fromHip[2]);
        return new double[] {at[0] + root.offX(), at[1] + WAIST + root.offY(), at[2] + root.offZ()};
    }

    /** How far the corner of the chest that strays the most is from the hips that it was on. */
    double waistGap(double tick) {
        PartPose body = pose(Part.BODY, tick);
        double most = 0;
        for (double x : new double[] {-HALF_CHEST, HALF_CHEST}) {
            for (double z : new double[] {-SOLE, SOLE}) {
                double[] at = rot(body).apply(x, 0, z);
                double dx = at[0] + body.offX() - x;
                double dy = at[1] + body.offY();
                double dz = at[2] + body.offZ() - z;
                most = Math.max(most, Math.sqrt(dx * dx + dy * dy + dz * dz));
            }
        }
        return most;
    }

    private PartPose pose(Part part, double tick) {
        return Optional.ofNullable(clip.parts().get(part)).map(t -> ClipSampler.sample(t, (float) tick)).orElse(PartPose.ZERO);
    }

    private static Rot rot(PartPose pose) { return Rot.ofDegrees(pose.rotX(), pose.rotY(), pose.rotZ()); }
}
