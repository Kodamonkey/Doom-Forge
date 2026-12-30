package dev.doomforge.mobility.core;

import dev.doomforge.stamina.core.StaminaState;

/** Whether the hands may take an edge, go up from it or off it, or help over something low. {@link MobilityRules} asks. */
public final class LedgeRules {
    /** With less they would let go at once. */
    static final float HANG_START_STAMINA = 0.25f;

    private LedgeRules() {}

    static Decision decide(MobilityMove move, MobilityState state, MobilityFacts facts, MobilityTuning tuning, Side side) {
        boolean server = side == Side.SERVER;
        // The jump key already does something else with an elytra on or in creative.
        if (facts.has(Flag.SPECTATOR) || facts.has(Flag.FLYING) || facts.has(Flag.GLIDING) || facts.has(Flag.RIDING)
                || facts.has(Flag.IN_FLUID) || facts.has(Flag.CLIMBING) || facts.has(Flag.ELYTRA_EQUIPPED) || facts.has(Flag.MAY_FLY)) {
            return Decision.reject(RejectReason.BAD_STATE);
        }
        if (facts.has(Flag.MOVEMENT_LOCKED) || state.plunging()) return Decision.reject(RejectReason.LOCKED);
        if (!facts.has(Flag.LOOSE_BODY)) return Decision.reject(RejectReason.NOT_LEARNED);
        return switch (move) {
            case LEDGE -> take(state, facts, server ? tuning.serverTimingSlack() : 0);
            case CLIMB_UP -> state.grip().held() == null ? Decision.reject(RejectReason.NO_EDGE) : Decision.accept(0);
            case LEDGE_JUMP -> state.grip().held() == null ? Decision.reject(RejectReason.NO_EDGE)
                    : !StaminaState.covers(facts.stamina(), tuning.cost(move)) ? Decision.reject(RejectReason.NO_STAMINA)
                    : Decision.accept(tuning.cost(move));
            case VAULT -> facts.vault() == null ? Decision.reject(RejectReason.NO_EDGE)
                    : !facts.has(Flag.GROUNDED) ? Decision.reject(RejectReason.BAD_STATE) : Decision.accept(0);
            default -> throw new IllegalArgumentException("not of the hands: " + move);
        };
    }

    private static Decision take(MobilityState state, MobilityFacts facts, int slack) {
        if (facts.has(Flag.GROUNDED)) return Decision.reject(RejectReason.ON_GROUND);
        if (facts.ledge() == null) return Decision.reject(RejectReason.NO_EDGE);
        if (facts.has(Flag.SMOOTH_EDGE)) return Decision.reject(RejectReason.SMOOTH);
        if (state.grip().tooSoon(facts.ledge(), facts.gameTime(), slack)) return Decision.reject(RejectReason.SAME_EDGE);
        return StaminaState.covers(facts.stamina(), HANG_START_STAMINA) ? Decision.accept(0) : Decision.reject(RejectReason.NO_STAMINA);
    }

    /**
     * Whether a key that was already down takes the edge, and not only a press: they have to be falling, and with no
     * blow in progress.
     */
    public static boolean heldTakes(double vy, boolean striking) { return vy < 0 && !striking; }
}
