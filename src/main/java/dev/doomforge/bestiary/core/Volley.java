package dev.doomforge.bestiary.core;

/** The three orbs of the wraith, one after another, and how high it floats. */
public final class Volley {
    public static final int SHOTS = 3;
    /** Any closer and Minecraft would forgive the second to whoever was hit by the first. */
    public static final int GAP = 11;
    /** From the first to the last, both counted. */
    public static final int TICKS = (SHOTS - 1) * GAP + 1;
    /** How long it stays within reach of a sword after the last one. */
    public static final int TIRED = 44;
    public static final double HIGH = 3;
    public static final double LOW = 0.35;

    private Volley() {}

    /** @param since ticks since the warning ended; the first orb leaves on 0 */
    public static boolean shoots(int since) { return since >= 0 && since < TICKS && since % GAP == 0; }

    /**
     * Height for its feet.
     *
     * @param ground  under it
     * @param ceiling over that ground, or infinity
     */
    public static double floats(double ground, double ceiling, double bodyHeight, boolean tired) {
        double wanted = ground + (tired ? LOW : HIGH);
        return Math.max(ground + 0.1, Math.min(wanted, ceiling - bodyHeight - 0.2));
    }
}
