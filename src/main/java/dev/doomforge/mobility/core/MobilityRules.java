package dev.doomforge.mobility.core;

/** The eight ordered rules (design 7.2) that decide whether a move is allowed. */
public final class MobilityRules {
    private MobilityRules() {}

    public static Decision decide(MobilityMove move, MobilityState state, MobilityFacts facts,
                                  MobilityTuning tuning, Side side) {
        boolean doubleJump = move == MobilityMove.DOUBLE_JUMP;

        // 1
        if (facts.has(Flag.SPECTATOR) || facts.has(Flag.FLYING) || facts.has(Flag.GLIDING)
                || facts.has(Flag.RIDING) || facts.has(Flag.IN_FLUID) || facts.has(Flag.CLIMBING)) {
            return Decision.reject(RejectReason.BAD_STATE);
        }
        // 2
        if (doubleJump && (facts.has(Flag.ELYTRA_EQUIPPED) || facts.has(Flag.MAY_FLY)
                || facts.has(Flag.NATIVE_AIR_JUMP))) {
            return Decision.reject(RejectReason.BAD_STATE);
        }
        // 3
        if (tuning.requireBattleMode() && !facts.has(Flag.BATTLE_MODE)) {
            return Decision.reject(RejectReason.WRONG_MODE);
        }
        // 4
        if (facts.has(Flag.GROUNDED)
                || (doubleJump && side == Side.CLIENT && state.airTicks() < tuning.minAirTicks())) {
            return Decision.reject(RejectReason.ON_GROUND);
        }
        // 5
        if (facts.has(Flag.MOVEMENT_LOCKED)) {
            return Decision.reject(RejectReason.LOCKED);
        }
        // 6
        int slack = side == Side.SERVER ? tuning.serverTimingSlack() : 0;
        if (state.tooSoon(facts.gameTime(), tuning, slack)) {
            return Decision.reject(RejectReason.TOO_SOON);
        }
        // 7
        int used = doubleJump ? state.airJumpsUsed() : state.airDashesUsed();
        if (used >= tuning.maxCharges(move)) {
            return Decision.reject(RejectReason.NO_CHARGES);
        }
        // 8
        float cost = tuning.cost(move) * facts.costMultiplier();
        if (facts.stamina() < cost) {
            return Decision.reject(RejectReason.NO_STAMINA);
        }
        return Decision.accept(cost);
    }
}
