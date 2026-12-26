package dev.doomforge.rival.core;

import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.BlowKind;

/**
 * Something of a player's that reaches a rival.
 *
 * @param index which hit of the combo, from 0
 * @param front it comes from where a guard covers
 * @param age   ticks since the player started it; 0 when nobody knows
 * @param toll  what it takes from a posture; null for whatever does not say it itself
 */
public record Hit(BlowKind kind, WeaponKind weapon, int index, boolean front, int age, Toll toll) {
    public Hit(BlowKind kind, WeaponKind weapon, int index, boolean front, int age) {
        this(kind, weapon, index, front, age, null);
    }

    /** With the weapon in hand: whoever strikes feels the answer. */
    public boolean byHand() {
        return kind.ofCombo() || kind == BlowKind.CRITICAL || kind == BlowKind.PLUNGE;
    }
}
