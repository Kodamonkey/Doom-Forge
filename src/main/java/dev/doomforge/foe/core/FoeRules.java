package dev.doomforge.foe.core;

/** The small rules of Minecraft's monsters when they fight a player. */
public final class FoeRules {
    /** How tall a player is. */
    private static final double STANDING = 1.8;
    /** Blocks around its body that Minecraft lets a mob reach. */
    public static final double VANILLA_REACH = 0.83;
    /** Monsters that take more than this from a player in Normal are strong enough already. */
    private static final double WEAK = 6;
    /** Closer than this, whoever has the turn is not pushed back by a common hit. */
    private static final double STEADY_DISTANCE = 3.5;
    public static final double LEAP_FROM = 2;
    public static final double LEAP_UP_TO = 4;

    private FoeRules() {}

    /** From centre to centre, for a body this wide. */
    public static double reach(double width, double extra) {
        return width / 2 + VANILLA_REACH + extra + BlowShape.PLAYER_HALF_WIDTH;
    }

    /** What to multiply the damage of a weak monster by. {@code attack} counts its weapon. */
    public static float damageFactor(boolean boosted, double attack, double factor, double cap) {
        if (!boosted || attack <= 0 || attack > WEAK) return 1;
        return (float) Math.max(1, Math.min(factor, cap / attack));
    }

    /**
     * Speed at which a slow monster approaches, as Minecraft's navigation wants it.
     *
     * @param attribute its movement speed
     * @param normal    what Minecraft gives the navigation
     * @param topSpeed  attribute times modifier that is never passed; 0.33 is 4.7 blocks per second
     */
    public static double approach(double attribute, double normal, double factor, double topSpeed) {
        if (attribute <= 0) return normal;
        return Math.max(normal, Math.min(normal * factor, topSpeed / attribute));
    }

    public static boolean steady(boolean hasTurn, double distance) { return hasTurn && distance <= STEADY_DISTANCE; }

    /** Far enough to jump, near enough to get there. */
    public static boolean leaps(double distance) { return distance >= LEAP_FROM && distance <= LEAP_UP_TO; }

    /** Whether a high sweep meets somebody who only stands there, with their feet so far above those of the attacker. */
    public static boolean sweepMeets(double up) { return up + STANDING > BlowShape.HIGH_SWEEP; }
}
