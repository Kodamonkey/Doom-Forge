package dev.doomforge.combat.core;

/**
 * How a kind of weapon changes the combo. All are multipliers except {@code reach}, in blocks added.
 *
 * @param time how long a hit takes, and with it the tick on which it lands
 * @param arc  width of the arc a hit covers
 */
public record WeaponProfile(double time, double damage, double knockback, double reach, double arc) {
    private static final double FULL_TURN = 360.0;

    public static WeaponProfile defaults(WeaponKind kind) {
        return switch (kind) {
            case NORMAL -> new WeaponProfile(1.0, 1.0, 1.0, 0.0, 1.0);
            case HEAVY -> new WeaponProfile(1.5, 1.15, 1.8, 1.0, 1.4);
            case LIGHT -> new WeaponProfile(0.65, 0.9, 0.4, -0.75, 0.7);
        };
    }

    public ComboTuning apply(ComboTuning t) {
        return new ComboTuning(t.enabled(), t.hits().stream().map(this::apply).toList(), t.chainWindowTicks(),
                t.reachBonus() + reach, Math.min(FULL_TURN, t.arcDegrees() * arc), t.secondaryFraction(),
                t.serverSlackTicks());
    }

    /** One hit as this kind of weapon plays it. */
    public HitSpec apply(HitSpec h) {
        return new HitSpec((int) Math.round(h.impactTick() * time), (int) Math.round(h.durationTicks() * time),
                (float) (h.damageFraction() * damage), (float) (h.knockback() * knockback));
    }
}
