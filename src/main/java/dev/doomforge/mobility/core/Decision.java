package dev.doomforge.mobility.core;

/** Outcome of a move request. */
public record Decision(boolean accepted, RejectReason reason, float staminaCost) {
    public static Decision accept(float staminaCost) {
        return new Decision(true, null, staminaCost);
    }

    public static Decision reject(RejectReason reason) {
        return new Decision(false, reason, 0f);
    }
}
