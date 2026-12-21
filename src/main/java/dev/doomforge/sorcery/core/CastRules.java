package dev.doomforge.sorcery.core;

import java.util.Set;

/** Pure cast check: the order of the checks is part of the design. */
public final class CastRules {
    private CastRules() {}

    public static CastDecision decide(Spell spell, int chargeTicks, SorceryState state,
            Set<CastFlag> flags, SorceryTuning t) {
        if (!t.enabled()) return CastDecision.reject(CastReject.DISABLED);
        if (flags.contains(CastFlag.BAD_STATE)) return CastDecision.reject(CastReject.BAD_STATE);
        if (flags.contains(CastFlag.LOCKED) || flags.contains(CastFlag.USING_ITEM)) {
            return CastDecision.reject(CastReject.BUSY);
        }
        if (state.cooldown(spell) > 0) return CastDecision.reject(CastReject.COOLDOWN);
        float cost = t.cost(spell, chargeTicks);
        if (state.essence() < cost) return CastDecision.reject(CastReject.NO_ESSENCE);
        return CastDecision.accept(cost);
    }
}
