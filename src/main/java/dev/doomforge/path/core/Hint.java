package dev.doomforge.path.core;

import java.util.Locale;
import java.util.Optional;

/** Short advice, each given once to each player, when it is of use. */
public enum Hint {
    /** The ember has just thrown its first spark. */
    MAP,
    /** The first sword in hand. */
    SWORD,
    /** Somebody has hurt them for the first time. */
    DASH,
    /** The first full streak. */
    CRITICAL,
    /** The first time wounded with a flask that still holds something. */
    FLASK,
    /** The first time inside the fog. */
    MURK,
    /** The first forge is behind them. */
    ROAD,
    /** The first form of the twin blades branch they learn. */
    FORMS,
    /** From the start, and to those who were already playing when there was none: there is a guide. */
    GUIDE;

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public static Optional<Hint> byId(String id) {
        for (Hint hint : values()) {
            if (hint.id().equals(id)) return Optional.of(hint);
        }
        return Optional.empty();
    }
}
