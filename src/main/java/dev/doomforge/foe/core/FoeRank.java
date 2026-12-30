package dev.doomforge.foe.core;

/** How big an enemy is, for the rules that they all share. */
public enum FoeRank {
    COMMON(12),
    HARD(18),
    /** Guardians and great bosses. */
    GUARDIAN(30);

    /** A common one has this much health or less. */
    public static final double COMMON_HEALTH = 40;

    private final float turn;

    FoeRank(float turn) { this.turn = turn; }

    /** @param sturdy it has a posture, or answers blows in some way of its own */
    public static FoeRank of(double health, boolean sturdy) { return health > COMMON_HEALTH || sturdy ? HARD : COMMON; }

    /** Degrees it turns in a tick, at most: whoever gets behind it stays there for a while. */
    public float turn() { return turn; }
}
