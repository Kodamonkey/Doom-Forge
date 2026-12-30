package dev.doomforge.mobility.core;

/** Tunable numbers for mobility; the config layer builds one of these. */
public record MobilityTuning(int maxAirJumps, int maxAirDashes,
        int minTicksBetweenMoves, int minAirTicks, int serverTimingSlack,
        float doubleJumpCost, float airDashCost, double doubleJumpVelocity,
        double dashSpeed, int dashTicks, double dashExitSpeed, int dashIFrameTicks,
        double airResponsiveness, int groundDashCooldownTicks, MovesTuning moves) {

    public static MobilityTuning defaults() {
        return new MobilityTuning(1, 1, 4, 3, 2, 2.0f, 1.5f, 0.42, 0.8, 6, 0.25, 8, 0.5, 15,
                MovesTuning.defaults());
    }

    public MobilityTuning withCharges(int maxAirJumps, int maxAirDashes) {
        return new MobilityTuning(maxAirJumps, maxAirDashes, minTicksBetweenMoves, minAirTicks,
                serverTimingSlack, doubleJumpCost, airDashCost, doubleJumpVelocity, dashSpeed, dashTicks,
                dashExitSpeed, dashIFrameTicks, airResponsiveness, groundDashCooldownTicks, moves);
    }

    public MobilityTuning withMinTicks(int minTicksBetweenMoves) {
        return new MobilityTuning(maxAirJumps, maxAirDashes, minTicksBetweenMoves, minAirTicks,
                serverTimingSlack, doubleJumpCost, airDashCost, doubleJumpVelocity, dashSpeed, dashTicks,
                dashExitSpeed, dashIFrameTicks, airResponsiveness, groundDashCooldownTicks, moves);
    }

    /** Stamina cost of a move. */
    public float cost(MobilityMove move) {
        return switch (move) {
            case DOUBLE_JUMP -> doubleJumpCost;
            case DASH -> airDashCost;
            case WALL_JUMP, LEDGE_JUMP -> moves.wallJumpCost();
            case GLIDE, PLUNGE, LEDGE, CLIMB_UP, VAULT -> 0f; // The glide and the edge are paid while they last; the plunge, on the ground.
            case ROLL, SLIDE -> StanceRules.of(move.stance()).cost();
        };
    }

    /**
     * Minimum ticks that must pass between two moves. Nothing starts during a dash but a wall jump, which cuts it
     * short: the wall already stopped it.
     */
    public int minGap(MobilityMove last, MobilityMove next) {
        if (next == MobilityMove.GLIDE || last == MobilityMove.DASH && next == MobilityMove.WALL_JUMP) return 0;
        if (last.onlyOnGround() && next == MobilityMove.DASH) return 0;
        if (next == MobilityMove.PLUNGE || next.onlyOnGround()) return last == MobilityMove.DASH ? dashTicks : 0;
        return last == MobilityMove.DASH ? Math.max(minTicksBetweenMoves, dashTicks) : minTicksBetweenMoves;
    }

    /** Charges allowed per flight for the given move. */
    public int maxCharges(MobilityMove move) {
        return switch (move) {
            case DOUBLE_JUMP -> maxAirJumps;
            case DASH -> maxAirDashes;
            case WALL_JUMP -> moves.maxWallJumps();
            case GLIDE, PLUNGE, ROLL, SLIDE, LEDGE, CLIMB_UP, LEDGE_JUMP, VAULT -> Integer.MAX_VALUE;
        };
    }
}
