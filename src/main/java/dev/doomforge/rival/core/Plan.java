package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;

/**
 * What a mind wants its body to do on this tick.
 *
 * @param near   blocks to keep at least while it circles
 * @param far    and at most
 * @param attack to begin now, or null
 * @param dodge  to begin now
 */
public record Plan(Feet feet, double near, double far, Attack attack, Dodge dodge) {
    public enum Feet {
        STAND,
        /** Around its opponent, between two distances. */
        CIRCLE,
        /** Straight at them. */
        CLOSE_IN,
        /** The same, faster than a player runs: {@link RivalBody#CHASE}. */
        CHASE,
        /** Away, still facing them. */
        BACK_OFF
    }

    public enum Dodge { NONE, ASIDE, BACK }

    public static Plan walk(Feet feet, double near, double far) {
        return new Plan(feet, near, far, null, Dodge.NONE);
    }

    public Plan strike(Attack what) { return new Plan(feet, near, far, what, dodge); }

    public Plan dodge(Dodge how) { return new Plan(feet, near, far, attack, how); }
}
