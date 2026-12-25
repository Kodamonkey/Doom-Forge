package dev.doomforge.combat.core;

/**
 * Tunable numbers for the plunge: a blow that falls on whoever is below.
 *
 * @param pitch          how far down the player has to look, in degrees
 * @param clearance      blocks of air that must be under the feet
 * @param speed          blocks per tick on the way down
 * @param baseDamage     damage on arrival, as a share of the weapon's
 * @param damagePerBlock what each block fallen adds to that share
 * @param maxDamage      the most that share gets to
 * @param radius         blocks around the feet that it reaches
 * @param knockback      push away from the centre, before enchantments
 * @param staggerTicks   how long it staggers an ordinary mob
 * @param recoveryTicks  how long the player stays on the ground afterwards, open and still
 * @param waveReach      blocks that the ground wave of a weapon with one runs, from a plunge or a critical
 * @param waveDamage     damage of that wave, as a share of the weapon's
 */
public record PlungeTuning(float pitch, double clearance, double speed, float baseDamage, float damagePerBlock,
        float maxDamage, double radius, float knockback, int staggerTicks, int recoveryTicks, double waveReach,
        float waveDamage) {
    /** The server's copy of the player may be this much lower, or have looked down a moment later. */
    private static final double CLEARANCE_SLACK = 0.75;
    private static final float PITCH_SLACK = 10f;

    public static PlungeTuning defaults() {
        return new PlungeTuning(50f, 2, 1.6, 1.5f, 0.08f, 2.5f, 2.5, 0.6f, 20, 12, 5, 0.5f);
    }

    /** Whether an attack means a plunge: on the way down, looking down, with enough air below. */
    public boolean starts(float pitch, double velocityY, boolean clear) {
        return velocityY < 0 && pitch >= this.pitch && clear;
    }

    /** The same question asked by the server, which does not know the player's speed. */
    public boolean allows(float pitch, boolean clear) {
        return pitch >= this.pitch - PITCH_SLACK && clear;
    }

    public double clearanceFor(boolean server) {
        return server ? Math.max(0, clearance - CLEARANCE_SLACK) : clearance;
    }

    /** Share of the weapon's damage after falling this many blocks, counted from the top of the fall. */
    public float share(double fallen) {
        return Math.min(Math.max(baseDamage, maxDamage), baseDamage + damagePerBlock * (float) Math.max(0, fallen));
    }

    /** Whether it reaches a body whose nearest point is this far from the feet of whoever lands. */
    public boolean reaches(double distance) {
        return distance <= radius;
    }
}
