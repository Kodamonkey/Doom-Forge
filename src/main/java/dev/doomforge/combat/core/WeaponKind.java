package dev.doomforge.combat.core;

/** How a weapon fights; each kind plays the same combo with its own {@link WeaponProfile}. */
public enum WeaponKind {
    NORMAL, HEAVY, LIGHT;

    /**
     * Whether a strike given with a weapon of this kind is cut by what is in the hand now.
     *
     * @param armed it is a weapon of the combo: anything else counts as {@link #NORMAL}, and cuts all the same
     */
    public boolean cutBy(WeaponKind held, boolean armed) { return !armed || held != this; }
}
