package dev.doomforge.combat.core;

/** How much posture a strike takes from a rival. */
public final class StrikePosture {
    private static final float BEAT = 1.5f;
    private static final float BARE_CHAIN_ON_BEAT = 4;
    private static final float BARE_CRITICAL = 30;

    private StrikePosture() {}

    /**
     * @param covered  the rival's guard is up
     * @param timed    the strike came out on the beat
     * @param repeated the same strike of a movement as the one before
     */
    public static float of(Move move, MoveSpec spec, boolean covered, boolean timed, boolean repeated) {
        return switch (move) {
            case CHAIN -> covered ? spec.posture() * (timed ? BEAT : 1) : timed ? BARE_CHAIN_ON_BEAT : 0;
            case CRITICAL -> covered ? spec.posture() : BARE_CRITICAL;
            default -> spec.posture() * (covered ? 1 : 0.5f) * (repeated ? 0.5f : 1);
        };
    }

    /** What is left of the cost of a critical if a parry opened the rival, which has already paid for that parry. */
    public static float afterParry(float critical) { return critical / 2; }
}
