package dev.doomforge.anim.core;

/** How high a body that plays clips gets, for what is drawn over it. In the model's pixels. */
public final class BodyTop {
    private static final double WAIST = 12;
    /** From the waist to the middle of the head. */
    private static final double UP = 16;
    private static final double HEAD = 4;
    private static final double STANDING = WAIST - UP - HEAD;

    private BodyTop() {
    }

    /** How far its head is under where it is on somebody who stands: 0 or more. {@code walk} as in {@link HalfMix#of}. */
    public static double sunk(HalfMix mix, double now, float walk) {
        double[] v = {0, -UP, 0};
        for (Part part : new Part[] {Part.BODY, Part.ROOT}) {
            Seen seen = mix.of(part, now, walk);
            float[] angles = seen.angles(0, 0, 0);
            v = Rot.ofRadians(angles[0], angles[1], angles[2]).apply(v[0], v[1], v[2]);
            v = new double[] {v[0] + seen.add().offX(), v[1] + seen.add().offY(), v[2] + seen.add().offZ()};
        }
        return Math.max(0, WAIST + v[1] - HEAD - STANDING);
    }
}
