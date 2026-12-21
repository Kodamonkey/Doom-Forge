package dev.doomforge.sorcery.core;

/** Charge, cost and damage math of the arcane bolt. */
public final class BoltMath {
    private BoltMath() {}

    /** 0..1 progress of the charge. */
    public static float chargeFraction(int chargeTicks, SorceryTuning t) {
        if (t.boltChargeTicks() <= 0) return 1f;
        int clamped = Math.max(0, Math.min(chargeTicks, t.boltChargeTicks()));
        return (float) clamped / t.boltChargeTicks();
    }

    public static float damage(int chargeTicks, SorceryTuning t) {
        return t.boltMinDamage() + (t.boltMaxDamage() - t.boltMinDamage()) * chargeFraction(chargeTicks, t);
    }

    public static float cost(int chargeTicks, SorceryTuning t) {
        return t.boltMinCost() + (t.boltMaxCost() - t.boltMinCost()) * chargeFraction(chargeTicks, t);
    }

    /**
     * The charge the server trusts: what the client claims, capped by the time that really passed
     * (plus slack), and by the full charge. 0 if charging never started.
     */
    public static int effectiveCharge(int claimed, long chargeStart, long now, SorceryTuning t) {
        if (chargeStart < 0) return 0;
        long real = now - chargeStart + t.chargeSlackTicks();
        long trusted = Math.min(claimed, real);
        return (int) Math.max(0, Math.min(trusted, t.boltChargeTicks()));
    }

    /** Holding the charge too long cancels the cast. */
    public static boolean cancelled(int heldTicks, SorceryTuning t) {
        return heldTicks > t.boltCancelTicks();
    }
}
