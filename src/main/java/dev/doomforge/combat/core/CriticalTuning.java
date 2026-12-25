package dev.doomforge.combat.core;

/**
 * Tunable numbers for the streak and the critical; the config layer builds one of these.
 *
 * @param streakHits   hits that connect in a row to charge the critical
 * @param streakTicks  ticks without connecting after which the streak is lost
 * @param hit          the critical itself, for a normal weapon
 * @param othersShare  share of its damage for the targets that are not aimed at
 * @param cost         stamina it takes when it starts
 * @param staggerTicks how long it staggers an ordinary mob
 * @param deepDamage   times the damage, for whoever knows the deep finish
 * @param deepStamina  stamina that whoever knows it gets back when it connects
 */
public record CriticalTuning(int streakHits, int streakTicks, HitSpec hit, float othersShare, float cost,
        int staggerTicks, float deepDamage, float deepStamina) {
    public static CriticalTuning defaults() {
        return new CriticalTuning(3, 40, new HitSpec(6, 16, 2f, 1f), 0.5f, 4f, 10, 1.5f, 3f);
    }
}
