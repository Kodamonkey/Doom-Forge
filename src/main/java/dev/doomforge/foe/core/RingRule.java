package dev.doomforge.foe.core;

/** How a monster without a turn waits: the nearest ones walk around the player, the others keep back. */
public final class RingRule {
    public static final int CIRCLERS = 6;
    private static final double NEAR = 3.8;
    private static final double FAR = 5.2;
    private static final double BACK_NEAR = 7;
    private static final double BACK_FAR = 9;
    /** How far they keep from whoever they cannot reach. */
    public static final double COVER = 8;
    /** From further away than this they come closer first. */
    public static final double COVERS_WITHIN = 9;
    /** Share of its walking pace: it watches, it does not run. */
    private static final float PACE = 0.65f;
    private static final float RETREAT = 0.8f;

    /** Forward and sideways, from -1 to 1. Sideways grows the angle around the player. */
    public record Step(float forward, float around) {
        public static final Step STAY = new Step(0, 0);
    }

    private RingRule() {}

    /** Within this distance it stops coming closer. */
    public static double outer(int rank) { return rank < CIRCLERS ? FAR + 0.3 : BACK_FAR; }

    /** Away from somebody who stands high, facing them. */
    public static Step cover(double distance) { return distance < COVER ? new Step(-RETREAT, 0) : Step.STAY; }

    /** @param way which way round, 1 or -1 */
    public static Step step(double distance, int rank, int way) {
        if (rank >= CIRCLERS) return distance < BACK_NEAR ? new Step(-RETREAT, 0) : Step.STAY;
        float forward = distance < NEAR ? -RETREAT : distance > FAR ? 0.5f : 0;
        return new Step(forward, way * PACE);
    }
}
