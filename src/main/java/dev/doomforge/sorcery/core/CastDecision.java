package dev.doomforge.sorcery.core;

/** Outcome of a cast check: accepted with a cost, or rejected with a reason. */
public record CastDecision(boolean accepted, CastReject reason, float cost) {
    public static CastDecision accept(float cost) { return new CastDecision(true, null, cost); }

    public static CastDecision reject(CastReject reason) { return new CastDecision(false, reason, 0f); }
}
