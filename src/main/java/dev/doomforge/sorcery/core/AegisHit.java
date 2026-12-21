package dev.doomforge.sorcery.core;

/**
 * What the Aegis needs to know about incoming damage.
 *
 * @param toSource direction from the defender to the damage origin, or {@code null} when it has none
 * @param unblockable computed by the game code from the damage type
 */
public record AegisHit(boolean selfInflicted, Vec toSource, boolean explosion, boolean unblockable) {}
