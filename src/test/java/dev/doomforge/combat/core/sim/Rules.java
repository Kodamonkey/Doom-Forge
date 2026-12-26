package dev.doomforge.combat.core.sim;

/**
 * What a simulated player obeys. {@code Duel} differs from the game in five things, and each can be told apart here;
 * the last two go together.
 *
 * @param newCore      the rules behind {@code combat.newCore}
 * @param slowed       striking slows the feet to six tenths and stops the run
 * @param freeDash     the dash takes no stamina
 * @param bareCritical with the streak full the critical comes at once; in the game some hit has to come before it
 * @param bodies       a rival steps up to 1.3 blocks from the player and not until touching them, and whoever is hit is
 *                     pushed: the player always, the rival only while it is helpless
 * @param rewards      only for the new core
 */
public record Rules(boolean newCore, boolean slowed, boolean freeDash, boolean bareCritical,
        boolean bodies, Rewards rewards) {
    /** The simulator that the numbers of today were made with. */
    public static final Rules DUEL = new Rules(false, true, true, true, false, Rewards.DESIGN);
    /** The same without the brake that the game does not have. */
    public static final Rules UNSLOWED = new Rules(false, false, true, true, false, Rewards.DESIGN);
    /** The game of today. */
    public static final Rules TODAY = new Rules(false, false, false, false, true, Rewards.DESIGN);
    public static final Rules NEW_CORE = with(Rewards.DESIGN);

    /** The new core paying something else. */
    public static Rules with(Rewards rewards) { return new Rules(true, false, false, false, true, rewards); }
}
