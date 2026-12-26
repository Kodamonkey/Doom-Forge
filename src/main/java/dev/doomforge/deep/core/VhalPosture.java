package dev.doomforge.deep.core;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.BlowKind;

/** How firm he stands (fights design, 10.2). Parries are what breaks it; at 0 he is open to everything for a while. */
public final class VhalPosture {
    public static final int BROKEN_TICKS = 80;
    private static final float PARRIED = 35;
    private static final int DELAY = 80;
    private static final float REGEN_PER_TICK = 0.5f;

    private final float max;
    private float left;
    private int calm;

    public VhalPosture(float max) {
        this.max = max;
        left = max;
    }

    public float left() { return left; }

    public float share() { return left / max; }

    public void fill() {
        left = max;
        calm = 0;
    }

    public void tick() {
        if (calm > 0) calm--;
        else left = Math.min(max, left + REGEN_PER_TICK);
    }

    /** Somebody parried him. True if that broke it. */
    public boolean parried() { return parried(Parry.NONE); }

    public boolean parried(Parry how) { return take(PARRIED * how.posture()); }

    /** What a blow takes from it, stopped by his guard or not. */
    public static float cost(BlowKind kind, WeaponKind weapon, int hit, boolean guarded) {
        float times = switch (weapon) {
            case NORMAL -> 1;
            case LIGHT -> 0.5f;
            case HEAVY -> 1.25f;
        };
        return switch (kind) {
            case COMBO, DASH_HIT, ROLL_HIT -> guarded ? (hit == 2 ? 12 : 8) * times : 0;
            case CRITICAL -> guarded ? 60 : 30;
            case PLUNGE -> guarded ? 40 : 20;
            case REPULSION -> guarded ? 20 : 0;
            case BOLT -> guarded ? 10 : 0;
            case CHARGED_BOLT -> guarded ? 25 : 5;
            case CONVERGENCE -> guarded ? 100 : 30;
            case ARCANE_CUT -> guarded ? 12 : 0;
            case FORM, SECOND_EDGE -> 0; // A form says it itself: Toll. The other blade is part of its hit.
        };
    }

    /** True if it broke: it is full again when he stands up. */
    public boolean take(float amount) {
        if (amount <= 0) return false;
        calm = DELAY;
        left -= amount;
        if (left > 0) return false;
        left = max;
        return true;
    }
}
