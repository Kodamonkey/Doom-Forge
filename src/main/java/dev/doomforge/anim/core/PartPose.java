package dev.doomforge.anim.core;

/** Rotation in degrees and offset in pixels (1/16 of a block) of one part. */
public record PartPose(float rotX, float rotY, float rotZ, float offX, float offY, float offZ) {
    public static final PartPose ZERO = new PartPose(0, 0, 0, 0, 0, 0);

    public static PartPose lerp(PartPose a, PartPose b, float t) {
        return new PartPose(mix(a.rotX, b.rotX, t), mix(a.rotY, b.rotY, t), mix(a.rotZ, b.rotZ, t),
                mix(a.offX, b.offX, t), mix(a.offY, b.offY, t), mix(a.offZ, b.offZ, t));
    }

    /** The same pose seen in a mirror, for the opposite side of the body. */
    public PartPose mirrored() { return new PartPose(rotX, -rotY, -rotZ, -offX, offY, offZ); }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
}
