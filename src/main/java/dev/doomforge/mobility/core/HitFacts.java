package dev.doomforge.mobility.core;

/** The properties of an incoming hit that the i-frame filter looks at. */
public record HitFacts(boolean hasAttacker, boolean explosion, boolean magic,
                       boolean bypassesArmor, boolean bypassesInvulnerability, boolean bypassesDodge) {}
