package dev.doomforge.foe.core;

import dev.doomforge.combat.core.Move;

/** What a player lands on someone who may answer. */
public enum BlowKind {
    COMBO, CRITICAL, PLUNGE, REPULSION, BOLT, CHARGED_BOLT, CONVERGENCE, ARCANE_CUT,
    /** Out of a dash and out of a roll. For whoever does not tell them apart, one of the combo. */
    DASH_HIT, ROLL_HIT,
    /** One of the cuts of a form of the twin blades branch, by hand. */
    FORM,
    /** The other blade, a moment after a hit of the chain: part of that hit, which has already been answered. */
    SECOND_EDGE;

    /** The one of a strike with the weapon. */
    public static BlowKind of(Move move) {
        return switch (move) {
            case CRITICAL -> CRITICAL;
            case DASH -> DASH_HIT;
            case ROLL -> ROLL_HIT;
            default -> COMBO;
        };
    }

    /** Comes flying, and not with the hand. */
    public boolean thrown() { return this == BOLT || this == CHARGED_BOLT || this == CONVERGENCE; }

    /** One of the strikes in a row that the weapon gives. */
    public boolean ofCombo() {
        return this == COMBO || this == DASH_HIT || this == ROLL_HIT || this == FORM || this == SECOND_EDGE;
    }
}
