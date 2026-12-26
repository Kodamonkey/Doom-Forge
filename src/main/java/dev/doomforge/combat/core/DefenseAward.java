package dev.doomforge.combat.core;

import dev.doomforge.foe.core.BlowPower;

/**
 * What whoever defends in time gets with the new core.
 *
 * @param stamina    that comes back
 * @param essence    that comes back
 * @param fullStreak the streak fills up; if not, a perfect step is worth one more hit of it
 * @param posture    that the attacker loses, besides what a parry takes
 * @param opens      ticks that it stays open, besides those of a parry
 */
public record DefenseAward(float stamina, float essence, boolean fullStreak, float posture, int opens) {
    private static final float RED_POSTURE = 25;
    private static final int RED_OPENS = 20;
    private static final int RED_OPENS_HEAD_ON = 30;

    public static DefenseAward of(Parry parry) {
        return switch (parry) {
            case NORMAL -> new DefenseAward(1, 5, true, 0, 0);
            case PERFECT -> new DefenseAward(3, 10, true, 0, 0);
            case NONE -> throw new IllegalArgumentException("Nothing was parried");
        };
    }

    /**
     * For a perfect step out of a blow.
     *
     * @param headOn   the blow was a thrust and the dash went towards whoever made it
     * @param dashCost the stamina that the dash took
     */
    public static DefenseAward step(BlowPower blow, boolean headOn, float dashCost) {
        return blow == BlowPower.UNSTOPPABLE
                ? new DefenseAward(dashCost, 0, true, RED_POSTURE, headOn ? RED_OPENS_HEAD_ON : RED_OPENS)
                : new DefenseAward(dashCost, 0, false, 0, 0);
    }
}
