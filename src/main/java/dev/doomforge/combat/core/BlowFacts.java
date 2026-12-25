package dev.doomforge.combat.core;

/**
 * What a blow is, as far as the guard cares.
 *
 * @param byHand      someone alive strikes directly, not through a projectile
 * @param unblockable nothing held in the hands stops it
 * @param unparryable it can be covered but not parried
 */
public record BlowFacts(boolean byHand, boolean projectile, boolean explosion, boolean magic, boolean unblockable,
        boolean unparryable) {
    public boolean guardable() { return byHand && !projectile && !explosion && !magic && !unblockable; }

    public boolean parryable() { return guardable() && !unparryable; }
}
