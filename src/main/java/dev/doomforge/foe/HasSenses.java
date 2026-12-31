package dev.doomforge.foe;

import dev.doomforge.foe.core.SenseKind;
import dev.doomforge.foe.core.Stealth;

/** Optional, for a mob of our own of the tag {@code senses_shadow}: how it differs from a common one. */
public interface HasSenses {
    default SenseKind senses() {
        return SenseKind.HUMAN;
    }

    /** It decides by itself for how long it remembers whoever it fights. */
    default boolean keepsItsFight() {
        return false;
    }

    /** It looks from where it is, and goes nowhere. */
    default boolean staysPut() {
        return false;
    }

    /** It holds a camp: also with {@link Stealth#CAMPS} shadow and silence mean something to it. */
    default boolean inCamp() {
        return false;
    }

    /** It pays attention to somebody new. */
    default boolean attends() {
        return true;
    }
}
