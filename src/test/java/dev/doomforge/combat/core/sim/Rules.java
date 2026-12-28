package dev.doomforge.combat.core.sim;

/**
 * What a simulated player obeys. {@link #DUEL}, the simulator before this one, differs from the game in five things: the
 * brake, the free dash, the bare critical, and bodies that are not pushed, which go together with when a strike is judged.
 *
 * @param newCore      the rules behind {@code combat.newCore}
 * @param slowed       striking slows the feet to six tenths and stops the run
 * @param freeDash     the dash takes no stamina
 * @param bareCritical with the streak full the critical comes at once; in the game some hit has to come before it
 * @param bodies       a rival steps up to 1.3 blocks from the player and not until touching them, and whoever is hit is
 *                     pushed: the player always, the rival only while it is helpless. A strike is judged once both have moved
 * @param straw        the body of straw of {@link StrawHands} in place of the player's, that lets the rival go first
 */
public record Rules(boolean newCore, boolean slowed, boolean freeDash, boolean bareCritical,
        boolean bodies, boolean straw) {
    /** The simulator that the numbers of today were made with. */
    public static final Rules DUEL = new Rules(false, true, true, true, false, false);
    /** The same without the brake that the game does not have. */
    public static final Rules UNSLOWED = new Rules(false, false, true, true, false, false);
    /** The game of today. */
    public static final Rules TODAY = new Rules(false, false, false, false, true, false);
    /** What the numbers of Gorm and Vhal were made with. */
    static final Rules STRAW = new Rules(false, false, false, true, false, true);
    public static final Rules NEW_CORE = new Rules(true, false, false, false, true, false);
}
