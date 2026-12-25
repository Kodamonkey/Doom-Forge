package dev.doomforge.combat.core;

/** Facts about the attacker that stop, delay or cancel a hit. */
public enum ComboFlag {
    /** No combo weapon in the main hand. */
    NO_WEAPON,
    /** Dead, spectating or otherwise unable to fight. */
    BAD_STATE,
    USING_ITEM,
    /** A bolt or Convergence being charged, or Farness held up: the hands are busy. */
    HOLDING_SPELL,
    /** Something holds the player's movement or actions. Only the server knows: a stagger. */
    LOCKED,
    /** The push of a dash is still going on. With the new core, any movement that still holds the hands back. */
    DASHING
}
