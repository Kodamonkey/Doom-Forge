package dev.doomforge.combat.core;

/**
 * What the weapons of the guardians do besides cutting. The Last Blade has no number of its own: its cut is the
 * one of the Arcane Edge.
 *
 * @param oathHeal         health that a parry with the Oath gives back
 * @param oathStaggerTicks added to how long that parry holds the attacker
 * @param needleEssence    essence won by each blow of the Veiled Needle that connects
 * @param waveReach        blocks that the ground wave of the Anvilbreaker runs
 * @param waveSpeed        blocks per tick
 * @param waveDamage       damage of that wave, as a share of the weapon's
 */
public record TrophyTuning(float oathHeal, int oathStaggerTicks, float needleEssence, double waveReach,
        double waveSpeed, float waveDamage) {
    /** The hit of the combo that throws the cut, counted from 0. */
    public static final int CUT_HIT = 2;

    public static TrophyTuning defaults() {
        return new TrophyTuning(2, 10, 3, 5, 0.6, 0.5f);
    }

    /**
     * Whether a blow throws the arcane cut.
     *
     * @param hit       of the combo, from 0, or {@link ComboState#CRITICAL}
     * @param edge      the Arcane Edge is lit
     * @param lastBlade the weapon in hand is the Last Blade
     */
    public static boolean throwsCut(int hit, boolean edge, boolean lastBlade) {
        return hit == CUT_HIT && (edge || lastBlade) || hit == ComboState.CRITICAL && edge;
    }
}
