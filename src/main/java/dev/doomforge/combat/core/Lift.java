package dev.doomforge.combat.core;

/**
 * The jump key right after a click throws whoever is in front into the air, in place of that strike. One per player and
 * per side: what is waited for is the player's own, and not each enemy's.
 */
public final class Lift {
    /** Ticks of the strike in which the key still changes it. */
    private static final int WINDOW = 3;
    private static final int WAIT_TICKS = 60;
    private static final float MOST_HEALTH = 40;
    public static final float COST = 1;
    /** Upwards, in blocks per tick: two blocks and a half. */
    public static final double THROW = 0.62;
    /** With the key still down the player goes after them this long after the contact, this fast. */
    public static final int FOLLOWS = 2;
    public static final double LEAP = 0.60;
    /** Full width of what counts as aimed at, in degrees. */
    public static final double CONE = 60;
    /** Ticks that whoever is in the air neither strikes nor walks: from the ground, and after each strike there. */
    public static final int HELPLESS = 20;
    public static final int HELD_HELPLESS = 16;

    private long readyAt = Long.MIN_VALUE;

    /** @param slack ticks that the two sides may be apart; 0 on the player's own */
    public static boolean inTime(ComboState combo, long now, int slack) {
        long age = now - combo.hitStart();
        return combo.active() && (combo.move() == Move.CHAIN || combo.move() == Move.CRITICAL)
                && age >= 1 - slack && age <= WINDOW + slack;
    }

    /** @param common it is nobody who fights back, and nothing holds it down */
    public static boolean lifts(float mostHealth, boolean common) { return common && mostHealth <= MOST_HEALTH; }

    public boolean ready(long now, int slack) { return now + slack >= readyAt; }

    public void used(long now) { readyAt = now + WAIT_TICKS; }
}
