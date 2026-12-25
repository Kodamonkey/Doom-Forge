package dev.doomforge.foe.core;

/** How whoever receives a blow answers it. */
public enum BlowResult {
    /** Nothing in the way. */
    LANDS,
    /** Stopped by a guard, a shield or an aegis: no damage, and a combo hit bounces. */
    BLOCKED,
    /** Turned against the attacker, whose hit is cut. No damage. */
    PARRIED
}
