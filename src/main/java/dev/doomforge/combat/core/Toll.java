package dev.doomforge.combat.core;

/** What a strike takes from the posture of whoever it reaches: with their guard up, and without it. */
public record Toll(float covered, float bare) {
    /**
     * Of the strike in progress.
     *
     * @param afterParry a parry opened the rival
     */
    public static Toll of(ComboState combo, boolean afterParry) { return new Toll(of(combo, true, afterParry), of(combo, false, afterParry)); }

    private static float of(ComboState combo, boolean covered, boolean afterParry) {
        return StrikePosture.of(combo.move(), combo.spec(), covered, combo.timed(), combo.repeated(), afterParry);
    }
}
