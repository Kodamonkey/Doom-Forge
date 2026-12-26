package dev.doomforge.combat.core;

/**
 * Tunable numbers for the guard and the parry; the config layer builds one of these. Times in ticks.
 *
 * @param raiseTicks        from the press until the guard stops blows
 * @param coneDegrees       full width of the front it covers
 * @param costShare         share of a blow's damage that stopping it takes from the stamina
 * @param breakTicks        without cover after a blow that could not be paid
 * @param parryTicks        a blow this long after the press, at most, is parried
 * @param missedPressTicks  from a press that parried nothing until another one can parry
 * @param parriedPressTicks the same after a press that did parry
 * @param staggerTicks      how long whoever was parried stays staggered
 * @param bounceTicks       added to the recovery of a hit that bounces off a guard
 * @param cutTicks          the same for a hit that was parried, and as long without guard and barely walking
 * @param serverSlackTicks  what the server forgives in the time between presses
 */
public record GuardTuning(boolean enabled, int raiseTicks, double coneDegrees, float costShare, float minCost,
        int breakTicks, int parryTicks, int missedPressTicks, int parriedPressTicks, int staggerTicks,
        int bounceTicks, int cutTicks, int serverSlackTicks) {
    public static GuardTuning defaults() {
        return new GuardTuning(true, 2, 120.0, 0.5f, 1f, 30, 5, 20, 10, 30, 6, 8, 2);
    }

    /** With the new core, guards that parry nothing are forgiven later, unless somebody has changed that in the settings. */
    public GuardTuning withNewCore() {
        return missedPressTicks != defaults().missedPressTicks ? this : new GuardTuning(enabled, raiseTicks, coneDegrees,
                costShare, minCost, breakTicks, parryTicks, 40, parriedPressTicks, staggerTicks, bounceTicks, cutTicks,
                serverSlackTicks);
    }

    /** Ticks that must have passed since the previous press for a new one to parry. */
    int wait(boolean parriedBefore, boolean server) {
        return Math.max(0, (parriedBefore ? parriedPressTicks : missedPressTicks) - (server ? serverSlackTicks : 0));
    }
}
