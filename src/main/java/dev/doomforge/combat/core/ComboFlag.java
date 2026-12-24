package dev.doomforge.combat.core;

/** Facts about the attacker that stop, delay or cancel a hit. */
public enum ComboFlag {
    /** No combo weapon in the main hand. */
    NO_WEAPON,
    /** Dead, spectating or otherwise unable to fight. */
    BAD_STATE,
    USING_ITEM,
    CHARGING_BOLT,
    /** Another system holds the player's movement or actions. */
    LOCKED,
    /** The push of a dash is still going on. */
    DASHING
}
