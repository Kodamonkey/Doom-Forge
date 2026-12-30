package dev.doomforge.combat.core;

/** What a strike takes from the posture of whoever it reaches: with their guard up, and without it. */
public record Toll(float covered, float bare) {
    /** Of the strike in progress. Only the rival knows whether a parry opened it: see {@link StrikePosture#afterParry}. */
    public static Toll of(ComboState combo) { return new Toll(of(combo, true), of(combo, false)); }

    /** Of a cut that says it itself: half of it without a guard in the way. */
    public static Toll of(int posture) { return new Toll(posture, posture / 2f); }

    private static float of(ComboState combo, boolean covered) {
        return StrikePosture.of(combo.move(), combo.spec(), covered, combo.timed(), combo.repeated())
                / combo.spec().cuts();
    }
}
