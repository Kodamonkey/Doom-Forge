package dev.doomforge.anim.core;

/**
 * How a body walks, runs, crouches, falls and stands, on top of Minecraft's own swing of the arms. The feet
 * follow a path over the ground and the knees bend as that path needs, so the one that carries the
 * weight stays on the ground. Angles in degrees as the model takes them, lengths in pixels.
 *
 * @param drop     how much lower the hips are
 * @param lean     of the torso, forward
 * @param twist    of the shoulders; positive brings the left one forward
 * @param armSwing share of Minecraft's arm swing to keep
 * @param armsOut  how far the arms open to the sides
 */
public record Gait(Leg right, Leg left, float drop, float lean, float twist, float rightElbow, float leftElbow,
        float armSwing, float armsOut) {
    /** From the hips to the ground in Minecraft's model, standing and crouching. */
    public static final double HIP = 12;
    public static final double CROUCHED_HIP = 9.68;
    /** Crouching, how much further back than Minecraft's the legs hang, so that they stay under the torso. */
    public static final float CROUCHED_BACK = 1.6f;
    /** And how far ahead of the hips the feet are, to hold what leans forward. */
    private static final double CROUCHED_FEET = 2.6;
    /** Sitting on something as high as a chair or a horse, and on the floor of a boat. */
    public static final Leg ON_A_SEAT = new Leg(-80, 0, 76);
    public static final Leg ON_THE_FLOOR = new Leg(-100, 0, 34);
    public static final float SEATED_ELBOW = 28;
    /** A knee is never quite straight: that looks stiff, and snaps when it starts to bend. */
    private static final double REACH = 11.85;
    /** Minecraft's walking amount from which steps have their full length. */
    private static final float FULL_STEP = 0.25f;

    /** One step: where the foot is along the way and how high. */
    private record Foot(double along, double height) {}

    /**
     * @param phase  Minecraft's walking phase: limbSwing * 0.6662
     * @param amount Minecraft's walking amount: limbSwingAmount
     * @param age    in ticks, for breathing
     */
    public static Gait of(double phase, float amount, boolean crouching, double age, Motion.Now m) {
        float moving = smooth(amount / FULL_STEP);
        float run = m.sprint() * moving;
        double breath = Math.sin(age * 0.09);
        double hip = crouching ? CROUCHED_HIP : HIP;

        // Lowest with both feet apart when walking; when running that is the leap, and the landing is low.
        double apart = sq(Math.cos(phase));
        double walkDrop = mix(0.25, crouching ? 0.6 : 1.35, apart);
        double drop = mix(0.17 + 0.03 * breath, mix(walkDrop, mix(1.2, 0.1, apart), run), moving)
                + (crouching ? 1.6 : 2.4) * m.dip();
        double down = hip - drop;

        double back = m.backward() * Math.PI;
        double ahead = crouching ? CROUCHED_FEET : 0;
        Leg right = step(phase + back, amount, moving, run, ahead, down, m, -1);
        Leg left = step(phase + back + Math.PI, amount, moving, run, ahead, down, m, 1);

        float air = m.air();
        if (air > 0) {
            float up = Math.max(0, m.rise());
            float fall = Math.max(0, -m.rise());
            right = Leg.lerp(right, new Leg(-28 - 16 * up, 3, 40 + 24 * up - 6 * fall), air);
            left = Leg.lerp(left, new Leg(6 + 4 * fall, -3, 32 + 6 * up + 10 * fall), air);
            drop *= 1 - air;
        }
        double sway = Math.cos(phase) * moving * (1 - air);
        float elbow = mix(mix(9 + (float) breath, 24, moving), 78, run);
        elbow = mix(elbow, 34, air);
        // The arm that comes forward folds a little more. The right one goes with the left leg.
        float fold = (float) sway * mix(9, 12, run);
        float lean = mix(mix(0.8f * (float) breath, 3 * m.forward(), moving), 13, run) + 5 * m.dip();
        return new Gait(right, left, (float) drop, crouching ? 0 : lean * (1 - 0.5f * air),
                (float) -sway * mix(5, 9, run), elbow + fold, elbow - fold,
                mix(1, mix(0.62f, 0.8f, run), moving),
                air * (6 + 16 * Math.max(0, -m.rise())) + 5 * m.dip());
    }

    /** @param side 1 for the left leg, -1 for the right one */
    private static Leg step(double phase, float amount, float moving, float run, double ahead, double down,
            Motion.Now m, int side) {
        Foot foot = foot(phase, amount, moving, run);
        double forward = ahead + foot.along * m.forward();
        // Sideways a leg opens and comes back, but does not cross the other one.
        double open = Math.abs(m.left()) * moving;
        double left = foot.along * m.left() * 0.4 + side * open * 2.9;
        double front = moving * (1 - Math.cos(phase)) / 2;
        return Leg.standing(forward, left, down - foot.height, REACH - front * mix(0.12, 0.45, run));
    }

    /** Goes forward through the air from 0 to pi, and back on the ground from pi to 2 pi. */
    private static Foot foot(double phase, float amount, float moving, float run) {
        double turn = phase % (2 * Math.PI);
        double p = turn < 0 ? turn + 2 * Math.PI : turn;
        double stride = moving * mix(5.4 + 2.2 * amount, 8.2, run);
        // A runner's foot goes further behind the hips than ahead of them.
        double along = -stride * Math.cos(p) - 1.2 * run * moving;
        // Highest early: the heel comes up first and then the knee brings the foot through.
        double lift = p < Math.PI ? Math.pow(Math.sin(Math.PI * Math.pow(p / Math.PI, 0.8)), 1.3) : 0;
        return new Foot(along, lift * moving * mix(1.2 + 1.6 * amount, 5.2, run));
    }

    private static float smooth(float t) {
        float c = Math.clamp(t, 0f, 1f);
        return c * c * (3 - 2 * c);
    }

    private static double sq(double v) { return v * v; }

    private static double mix(double a, double b, double t) { return a + (b - a) * t; }

    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
}
