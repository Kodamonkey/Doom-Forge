package dev.doomforge.anim.core;

/**
 * An arm by itself, for a hand that holds on to something while the torso that it hangs from turns. Places are in the model's
 * pixels, before the hips carry them: x to the player's left, y down, z backwards.
 *
 * @param upper from the shoulder to the elbow, on the torso
 * @param fore  from the elbow to the fist, on the upper arm
 * @param side  1 for the left arm of the body, -1 for the right one
 */
record Arm(Quat upper, Quat fore, int side) {
    private static final double WAIST = 12;
    private static final double SHOULDER_X = 5;
    private static final double SHOULDER_Y = 2;
    private static final double UPPER = 4;
    private static final double FORE = 4.5;
    /** An elbow is never quite straight: past this a little more reach would be a lot of elbow. */
    private static final double LONGEST = UPPER + FORE - 0.02;
    private static final double SHORTEST = 1.5;
    /** The shoulder gives with the arm, and the arm goes from the shoulder. */
    private static final int ROUNDS = 6;

    /** Where the fist is with the torso like this. */
    double[] fist(PartPose torso) { return carried(torso, plus(elbow(), upper.times(fore).apply(0, FORE, 0))); }

    double[] elbow(PartPose torso) { return carried(torso, elbow()); }

    private double[] elbow() { return plus(shoulder(upper), upper.apply(0, UPPER, 0)); }

    private double[] shoulder(Quat arm) {
        double[] gives = Joint.shoulder(arm.rot());
        return new double[] {SHOULDER_X * side + gives[0], SHOULDER_Y + gives[1], gives[2]};
    }

    /** The arm with its fist where it was, or as near as it reaches, now that the torso is like {@code after}. */
    Arm keeping(PartPose before, PartPose after) {
        if (before.equals(after)) return this;
        double[] to = back(after, fist(before));
        double[] bend = back(after, elbow(before));
        Quat arm = upper;
        double fold = 0;
        for (int i = 0; i < ROUNDS; i++) {
            double[] from = shoulder(arm);
            double[] way = minus(to, from);
            double far = length(way);
            double reach = Math.clamp(far, SHORTEST, LONGEST);
            double[] along = times(way, 1 / Math.max(far, 1e-6));
            double[] aside = minus(bend, from);
            aside = plus(aside, times(along, -dot(aside, along)));
            if (length(aside) < 1e-4) return this;
            aside = times(aside, 1 / length(aside));
            double ahead = (UPPER * UPPER + reach * reach - FORE * FORE) / (2 * reach);
            double out = Math.sqrt(Math.max(0, UPPER * UPPER - ahead * ahead));
            double[] down = times(plus(times(along, ahead), times(aside, out)), 1 / UPPER);
            double[] on = times(minus(times(along, reach), times(down, UPPER)), 1 / FORE);
            fold = Math.acos(Math.clamp(dot(down, on), -1, 1));
            // An elbow folds ahead: the forearm leans from the upper arm towards its front, which is -z.
            double[] rear = minus(times(down, Math.cos(fold)), on);
            rear = times(rear, 1 / Math.max(length(rear), 1e-9));
            arm = Quat.of(cross(down, rear), down, rear);
        }
        return new Arm(arm.near(upper), Quat.ofRadians(-fold, 0, 0).near(fore), side);
    }

    private static double[] carried(PartPose torso, double[] v) {
        double[] out = Quat.of(torso).apply(v[0], v[1] - WAIST, v[2]);
        return new double[] {out[0] + torso.offX(), out[1] + WAIST + torso.offY(), out[2] + torso.offZ()};
    }

    private static double[] back(PartPose torso, double[] v) {
        double[] out = Quat.of(torso).back().apply(v[0] - torso.offX(), v[1] - WAIST - torso.offY(), v[2] - torso.offZ());
        return new double[] {out[0], out[1] + WAIST, out[2]};
    }

    private static double[] plus(double[] a, double[] b) { return new double[] {a[0] + b[0], a[1] + b[1], a[2] + b[2]}; }

    private static double[] minus(double[] a, double[] b) { return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }

    private static double[] times(double[] a, double by) { return new double[] {a[0] * by, a[1] * by, a[2] * by}; }

    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }

    private static double length(double[] a) { return Math.sqrt(dot(a, a)); }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
}
