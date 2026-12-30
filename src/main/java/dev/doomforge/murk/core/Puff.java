package dev.doomforge.murk.core;

/** Where a breath that is blown gets to. */
public final class Puff {
    /** Blocks. */
    public static final double REACH = 4;
    /** Degrees to each side. */
    public static final double HALF_ANGLE = 40;
    /** This close, being in front is enough. */
    private static final double AT_THE_MOUTH = 1;
    private static final double LEAST_COSINE = Math.cos(Math.toRadians(HALF_ANGLE));

    private Puff() {
    }

    /** Whether it reaches something that is there as seen from the mouth. */
    public static boolean reaches(double lookX, double lookY, double lookZ, double x, double y, double z) {
        double look = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        double away = Math.sqrt(x * x + y * y + z * z);
        if (look == 0 || away > REACH) {
            return false;
        }
        double along = (lookX * x + lookY * y + lookZ * z) / look;
        return along >= (away <= AT_THE_MOUTH ? 0 : away * LEAST_COSINE);
    }
}
