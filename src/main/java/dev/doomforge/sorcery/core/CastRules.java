package dev.doomforge.sorcery.core;

import java.util.Set;

/** Pure cast check: the order of the checks is part of the design. */
public final class CastRules {
    private CastRules() {}

    /** Whether the key of a held spell may be pressed: as if it were let go at the first tick that counts. */
    public static CastDecision mayStart(Spell spell, SorceryState state, Set<CastFlag> flags, SorceryTuning t) {
        return decide(spell, spell == Spell.CONVERGENCE ? t.convergence().fuseTicks() : 0, state, flags, t);
    }

    public static CastDecision decide(Spell spell, int chargeTicks, SorceryState state,
            Set<CastFlag> flags, SorceryTuning t) {
        if (!t.enabled()) return CastDecision.reject(CastReject.DISABLED);
        if (flags.contains(CastFlag.BAD_STATE)) return CastDecision.reject(CastReject.BAD_STATE);
        if (flags.contains(CastFlag.NOT_LEARNED)) return CastDecision.reject(CastReject.NOT_LEARNED);
        if (flags.contains(CastFlag.LOCKED) || flags.contains(CastFlag.USING_ITEM)) {
            return CastDecision.reject(CastReject.BUSY);
        }
        if (flags.contains(CastFlag.NO_WEAPON)) return CastDecision.reject(CastReject.NO_WEAPON);
        // Whoever holds the world off does not act on it either, nor raises it twice.
        if (state.farnessUp()) return CastDecision.reject(CastReject.BUSY);
        if (state.cooldown(spell) > 0) return CastDecision.reject(CastReject.COOLDOWN);
        if (spell == Spell.CONVERGENCE && chargeTicks < t.convergence().fuseTicks()) {
            return CastDecision.reject(CastReject.NOT_CHARGED);
        }
        float cost = t.cost(spell, chargeTicks);
        if (state.essence() < cost) return CastDecision.reject(CastReject.NO_ESSENCE);
        return CastDecision.accept(cost);
    }
}
