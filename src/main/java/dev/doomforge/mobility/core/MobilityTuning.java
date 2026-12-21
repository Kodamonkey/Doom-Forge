package dev.doomforge.mobility.core;

/** Tunable numbers for mobility; the config layer builds one of these. */
public record MobilityTuning(boolean requireBattleMode, int maxAirJumps, int maxAirDashes,
        int minTicksBetweenMoves, int minAirTicks, int serverTimingSlack,
        float doubleJumpCost, float airDashCost, double doubleJumpVelocity,
        double dashSpeed, int dashTicks, double dashExitSpeed, int dashIFrameTicks,
        double airControlBoost, double airControlMaxSpeed, int groundDashCooldownTicks) {

    public static MobilityTuning defaults() {
        return new MobilityTuning(false, 1, 1, 4, 3, 2, 2.0f, 3.0f, 0.42, 0.8, 6, 0.25, 8, 0.015, 0.35, 10);
    }

    public MobilityTuning withRequireBattleMode(boolean value) {
        return new MobilityTuning(value, maxAirJumps, maxAirDashes, minTicksBetweenMoves, minAirTicks,
                serverTimingSlack, doubleJumpCost, airDashCost, doubleJumpVelocity, dashSpeed, dashTicks,
                dashExitSpeed, dashIFrameTicks, airControlBoost, airControlMaxSpeed, groundDashCooldownTicks);
    }

    public MobilityTuning withCharges(int maxAirJumps, int maxAirDashes) {
        return new MobilityTuning(requireBattleMode, maxAirJumps, maxAirDashes, minTicksBetweenMoves, minAirTicks,
                serverTimingSlack, doubleJumpCost, airDashCost, doubleJumpVelocity, dashSpeed, dashTicks,
                dashExitSpeed, dashIFrameTicks, airControlBoost, airControlMaxSpeed, groundDashCooldownTicks);
    }

    public MobilityTuning withMinTicks(int minTicksBetweenMoves) {
        return new MobilityTuning(requireBattleMode, maxAirJumps, maxAirDashes, minTicksBetweenMoves, minAirTicks,
                serverTimingSlack, doubleJumpCost, airDashCost, doubleJumpVelocity, dashSpeed, dashTicks,
                dashExitSpeed, dashIFrameTicks, airControlBoost, airControlMaxSpeed, groundDashCooldownTicks);
    }

    /** Base stamina cost of a move, before the armor-weight multiplier. */
    public float cost(MobilityMove move) {
        return move == MobilityMove.DOUBLE_JUMP ? doubleJumpCost : airDashCost;
    }

    /** Minimum ticks that must pass after the given move before another one. */
    public int minGapAfter(MobilityMove last) {
        return last == MobilityMove.DASH ? Math.max(minTicksBetweenMoves, dashTicks) : minTicksBetweenMoves;
    }

    /** Charges allowed per flight for the given move. */
    public int maxCharges(MobilityMove move) {
        return move == MobilityMove.DOUBLE_JUMP ? maxAirJumps : maxAirDashes;
    }
}
