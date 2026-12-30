package dev.doomforge.combat.core;

/**
 * What would stop a blow.
 *
 * @param parry how well, with the new core, if it is a parry
 */
public record Defended(Defense by, Parry parry) {}
