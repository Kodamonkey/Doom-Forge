package dev.doomforge.sorcery.core;

/** Charge, cost and damage math of the arcane bolt. */
public final class BoltMath {
    /** Slowest bolt speed the config allows, in blocks per tick; slower or bad speeds count as this. */
    public static final double MIN_SPEED = 0.1;
    /** Extra ticks a bolt lives past the time its range needs. */
    public static final int LIFETIME_SLACK_TICKS = 20;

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

    /**
     * The largest charge in {@code 0..boltChargeTicks} whose {@link #cost} the given essence can pay,
     * or -1 when not even an uncharged bolt is affordable. The client stops the charge growing here.
     */
    public static int maxAffordableCharge(float essence, SorceryTuning t) {
        for (int charge = Math.max(0, t.boltChargeTicks()); charge >= 0; charge--) {
            if (cost(charge, t) <= essence) return charge;
        }
        return -1;
    }

    /**
     * Ticks a bolt may live whatever happens to its range: the time to fly {@code range} at
     * {@code speed}, plus {@link #LIFETIME_SLACK_TICKS}. Bad numbers give a short, finite life.
     */
    public static int lifetimeTicks(double range, double speed) {
        double r = Double.isNaN(range) ? 0.0 : Math.max(0.0, range);
        double v = speed >= MIN_SPEED && Double.isFinite(speed) ? speed : MIN_SPEED;
        double flight = Math.ceil(r / v);
        return (int) Math.min(flight, Integer.MAX_VALUE - LIFETIME_SLACK_TICKS) + LIFETIME_SLACK_TICKS;
    }

    /** Whether a bolt that is at {@code at} and flies that way goes away from these eyes. */
    public static boolean leaves(Vec eyes, Vec at, Vec motion) { return at.subtract(eyes).dot(motion) > 0; }

    /** Holding the charge too long cancels the cast. */
    public static boolean cancelled(int heldTicks, SorceryTuning t) {
        return heldTicks > t.boltCancelTicks();
    }
}
