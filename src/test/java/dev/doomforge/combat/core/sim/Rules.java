package dev.doomforge.combat.core.sim;

/**
 * What a simulated player obeys. {@code Duel} differs from the game in three things, and each can be told apart here.
 *
 * @param newCore      the rules behind {@code combat.newCore}
 * @param slowed       striking slows the feet to six tenths and stops the run
 * @param freeDash     the dash takes no stamina
 * @param bareCritical with the streak full the critical comes at once; in the game some hit has to come before it
 * @param rewards      only for the new core
 */
public record Rules(boolean newCore, boolean slowed, boolean freeDash, boolean bareCritical,
        Rewards rewards) {
    /** The simulator that the numbers of today were made with. */
    public static final Rules DUEL = new Rules(false, true, true, true, Rewards.DESIGN);
    /** The same without the brake that the game does not have. */
    public static final Rules UNSLOWED = new Rules(false, false, true, true, Rewards.DESIGN);
    /** The game of today. */
    public static final Rules TODAY = new Rules(false, false, false, false, Rewards.DESIGN);
    public static final Rules NEW_CORE = new Rules(true, false, false, false, Rewards.DESIGN);
}
