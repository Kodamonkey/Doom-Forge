package dev.doomforge.foe.core;

/** What can be heard of a player, and from how far. */
public enum Noise {
    CLIMB(2, false),
    /** A dash while crouching, or a roll. */
    LOW_MOVE(3, false),
    WALK(5, false),
    AIR_JUMP(5, false),
    DASH(6, false),
    RUN(10, false),
    /** A door or a chest. */
    LID(6, true),
    ARROW(8, true),
    FALL(8, true),
    BOLT(12, true),
    PLUNGE(14, true),
    BREAK(14, true),
    MUSIC(14, true),
    SHOUT(14, true),
    /** Steel against steel. */
    STEEL(16, true),
    EXPLOSION(32, true);

    private static final double OF_A_STEP = 12;
    private static final double OF_A_BLOW = 55;
    private static final double THROUGH_A_WALL = 0.6;
    /** Of its radius: up to here it is heard whole, and half as much at the end. */
    private static final double WHOLE = 0.5;
    private static final double HARD_FALL = 3;
    private static final double HUSHED_FALL = 8;

    private final double radius;
    private final double most;

    Noise(double radius, boolean blow) {
        this.radius = radius;
        most = blow ? OF_A_BLOW : OF_A_STEP;
    }

    public double radius() { return radius; }

    public boolean reaches(double distance, boolean walled) { return distance <= heardFrom(walled); }

    /** What it adds to the suspicion of whoever is this far. */
    public double adds(double distance, boolean walled) {
        double share = distance / heardFrom(walled);
        return share > 1 ? 0 : share <= WHOLE ? most : most * (1.5 - share);
    }

    /** Whether it is worth finding out if there is a wall between. */
    public boolean wallMatters(double distance) { return adds(distance, false) != adds(distance, true); }

    /**
     * Whether whoever holds their breath does not make it.
     *
     * @param fallen blocks they came down from
     */
    public boolean hushed(double fallen) {
        return this == WALK || this == RUN || this == AIR_JUMP || this == FALL && fallen <= HUSHED_FALL;
    }

    private double heardFrom(boolean walled) { return walled ? radius * THROUGH_A_WALL : radius; }

    /** Of whoever comes down from this high; null if it is not heard. */
    public static Noise landing(double blocks, boolean soft, boolean crouching) {
        return soft ? null : blocks > HARD_FALL ? FALL : crouching ? null : WALK;
    }
}
