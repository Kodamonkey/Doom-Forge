package dev.doomforge.sorcery.core;

import java.util.Set;

/** Decides a cast and, if accepted, charges it. A rejection changes nothing. */
public final class SorceryService {
    private SorceryService() {}

    public static CastDecision cast(Spell spell, int chargeTicks, SorceryState state,
            Set<CastFlag> flags, SorceryTuning t) {
        CastDecision decision = CastRules.decide(spell, chargeTicks, state, flags, t);
        if (decision.accepted()) state.record(spell, decision.cost(), t);
        return decision;
    }
}
