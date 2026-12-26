package dev.doomforge.combat.core.sim;

/**
 * What the new core pays for a good defence and asks for a roll: numbers of nucleo.md (sections 7 and 8) that no
 * class of {@code core} holds yet. When one does, it is read from there and leaves this list.
 *
 * @param parryPosture   what a parry takes from the rival; {@code perfectPosture}, a perfect one
 * @param parryStamina   what a parry gives back; {@code perfectStamina}, a perfect one
 * @param stepStamina    what a perfect step gives back
 * @param stepRests      after it the next dash does not wait
 * @param stepPosture    what it takes from the rival if nothing stops the blow
 * @param stepOpens      ticks that it opens them then; {@code stepIntoThrust}, if the dash went towards a thrust
 * @param rollCost       stamina of a roll, which does not hold it back
 * @param guardForgives  ticks without pressing that wipe out the guards that parried nothing
 */
public record Rewards(float parryPosture, float perfectPosture, float parryStamina, float perfectStamina,
        float stepStamina, boolean stepRests, float stepPosture, int stepOpens, int stepIntoThrust, float rollCost,
        int guardForgives) {
    public static final Rewards DESIGN = new Rewards(35, 42, 1, 3, 3, true, 25, 20, 30, 1.5f, 20);

    public Rewards roll(float cost) {
        return new Rewards(parryPosture, perfectPosture, parryStamina, perfectStamina, stepStamina, stepRests, stepPosture,
                stepOpens, stepIntoThrust, cost, guardForgives);
    }

    public Rewards step(float stamina) {
        return new Rewards(parryPosture, perfectPosture, parryStamina, perfectStamina, stamina, stepRests, stepPosture,
                stepOpens, stepIntoThrust, rollCost, guardForgives);
    }

    public Rewards forgives(int ticks) {
        return new Rewards(parryPosture, perfectPosture, parryStamina, perfectStamina, stepStamina, stepRests, stepPosture,
                stepOpens, stepIntoThrust, rollCost, ticks);
    }
}
