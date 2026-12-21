package dev.doomforge.mobility.core;

/** Server-side entry point: decide, charge stamina, then record. */
public final class MobilityService {
    private MobilityService() {}

    public static Decision request(MobilityMove move, MobilityState state, MobilityFacts facts,
                                   MobilityTuning tuning, StaminaPort stamina) {
        Decision d = MobilityRules.decide(move, state, facts, tuning, Side.SERVER);
        if (!d.accepted()) return d;
        if (!stamina.consume(d.staminaCost())) return Decision.reject(RejectReason.NO_STAMINA);
        state.record(move, facts.gameTime(), tuning, facts.has(Flag.GROUNDED));
        return d;
    }
}
