package dev.doomforge.mobility.core;

import dev.doomforge.foe.core.BlowShape;

/** A dash that begins at the last moment and takes the player out of a blow. */
public final class PerfectStep {
    /** Ticks after its start in which it may be one. */
    public static final int TICKS = 3;
    /** Cosine of the furthest that a dash may point away from whoever it goes for. */
    private static final double TOWARDS = Math.cos(Math.toRadians(45));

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

    /** Whether a dash goes for somebody who stood at ({@code dx}, {@code dz}) from where it began. */
    public static boolean towards(Dir dash, double dx, double dz) {
        return dash.x() * dx + dash.z() * dz > TOWARDS * Math.hypot(dx, dz);
    }
}
