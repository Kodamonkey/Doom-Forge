package dev.doomforge.mobility.core;

import dev.doomforge.foe.core.BlowShape;

/** A dash that begins at the last moment and takes the player out of a blow. */
public final class PerfectStep {
    private static final int TICKS = 3;

    private PerfectStep() {}

    /**
     * Whether the dash dodged this blow just in time. That the player took no damage is up to the caller.
     *
     * @param dashStart      when it began, or {@link Long#MIN_VALUE} if there was none
     * @param contact        when the blow landed
     * @param from           where the player stood when it began, seen from the attacker
     * @param attackerHeight in blocks
     */
    public static boolean dodged(long dashStart, long contact, BlowShape blow, BlowShape.Spot from, double attackerHeight) {
        return dashStart <= contact && dashStart >= contact - TICKS && blow.catches(from, attackerHeight);
    }
}
