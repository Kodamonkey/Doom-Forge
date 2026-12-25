package dev.doomforge.deep.core;

/**
 * How much stronger he comes back after each victory.
 *
 * @param healthEach added share of health per victory
 * @param harmEach   added share of damage per victory
 * @param most       victories that count
 */
public record EchoRule(double healthEach, double harmEach, int most) {
    public static EchoRule defaults() { return new EchoRule(0.5, 0.25, 5); }

    /** Which echo waits for somebody who has won so many times; 0 is the smith himself. */
    public int level(int victories) { return Math.clamp(victories, 0, most); }

    /** Minecraft allows no more than 1024 of health, so he keeps his own and each blow takes that much less. */
    public double health(int level) { return 1 + healthEach * level(level); }

    public double harm(int level) { return 1 + harmEach * level(level); }
}
