package dev.doomforge.foe.core;

import dev.doomforge.mobility.core.Stance;

/**
 * What an enemy can tell of whoever it fights, for choosing its answer. {@link Against} asks it.
 *
 * @param feet     how the feet hold them
 * @param up       blocks from the enemy's feet to theirs
 * @param behind   at its back
 * @param still    ticks without moving from their place
 * @param guarding with the guard up
 * @param casting  charging a spell
 */
public record Foe(Stance feet, double up, boolean behind, int still, boolean guarding, boolean casting) {
    /** In front, on the same floor and with nothing special about them. */
    public static final Foe PLAIN = new Foe(Stance.NONE, 0, false, 0, false, false);
    /** Over any jump. */
    private static final double HIGH = 1.5;
    private static final int STILL = 20;

    public boolean high() { return up > HIGH; }

    public boolean stands() { return still >= STILL; }
}
