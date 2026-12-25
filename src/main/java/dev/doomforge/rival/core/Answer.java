package dev.doomforge.rival.core;

import dev.doomforge.foe.core.BlowResult;

/**
 * What a rival does with a hit.
 *
 * @param stagger ticks it is left helpless
 * @param cuts    whatever blow it was making ends here
 * @param dodges  it goes by without touching it
 * @param through share of the damage that enters although it was stopped
 */
public record Answer(BlowResult result, int stagger, boolean cuts, boolean dodges, float through) {
    public static final Answer LANDS = new Answer(BlowResult.LANDS, 0, false, false, 0);
    public static final Answer BLOCKED = new Answer(BlowResult.BLOCKED, 0, false, false, 0);
    public static final Answer PARRIED = new Answer(BlowResult.PARRIED, 0, false, false, 0);
    public static final Answer DODGED = new Answer(BlowResult.LANDS, 0, false, true, 0);

    public Answer staggered(int ticks) { return new Answer(result, ticks, ticks > 0 || cuts, dodges, through); }

    public Answer cutting() { return new Answer(result, stagger, true, dodges, through); }

    public Answer letting(float share) { return new Answer(result, stagger, cuts, dodges, share); }
}
