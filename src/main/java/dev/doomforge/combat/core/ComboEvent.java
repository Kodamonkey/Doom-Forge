package dev.doomforge.combat.core;

import java.util.List;

/** Something that happened to hit number {@code hit} (from 0, or {@link ComboState#CRITICAL}), started by the press numbered {@code seq}. */
public record ComboEvent(Type type, int hit, int seq) {
    public enum Type {
        STARTED, IMPACT, ENDED, CANCELLED,
        /** A press that was waiting for its turn and will never become a hit; {@code hit} means nothing. */
        DROPPED
    }

    public boolean critical() { return hit == ComboState.CRITICAL; }

    /** True if the hit started by the press {@code seq} was cancelled among these events. */
    public static boolean cancelled(List<ComboEvent> events, int seq) {
        return events.stream().anyMatch(e -> e.type == Type.CANCELLED && e.seq == seq);
    }
}
