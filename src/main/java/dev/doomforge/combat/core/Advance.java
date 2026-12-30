package dev.doomforge.combat.core;

import dev.doomforge.mobility.core.Dir;

/** The step that a strike adds to whoever is walking forward already. It never turns the camera. */
public final class Advance {
    /** Full width of where it looks for somebody to walk up to, in degrees. */
    public static final double AIM = 60;
    /** Blocks down that it still steps into. */
    public static final double DROP = 3;
    private static final double TURN = Math.toRadians(15);

    private Advance() {}

    /**
     * Where the step goes: ahead, or a little aside if somebody is there.
     *
     * @param ahead where the player looks, of length 1
     * @param x     from the player to whoever they aim at
     */
    public static Dir towards(Dir ahead, double x, double z) {
        double along = x * ahead.x() + z * ahead.z();
        double aside = x * ahead.z() - z * ahead.x();
        double turn = Math.clamp(Math.atan2(aside, along), -TURN, TURN);
        double sin = Math.sin(turn);
        double cos = Math.cos(turn);
        return new Dir(ahead.x() * cos + ahead.z() * sin, ahead.z() * cos - ahead.x() * sin);
    }
}
