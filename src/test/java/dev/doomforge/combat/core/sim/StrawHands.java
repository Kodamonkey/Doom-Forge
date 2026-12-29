package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.DefenseRule;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.rival.core.Answer;

/**
 * The body of straw that Gorm and Vhal were tuned with: a table of three swings, a critical, a dash, a jump and a parry
 * that it asks for on the tick that it wants. It is what their numbers of today are measured with, and nothing else.
 */
final class StrawHands extends Hands {
    private static final int NEVER = -1000;
    private static final int[] SWING_TICKS = {8, 8, 12};
    private static final int[] SWING_LANDS = {3, 3, 5};
    private static final double[] SWING_SHARE = {0.75, 0.75, 1.1};
    private static final int CRITICAL_TICKS = 16;
    private static final int CRITICAL_LANDS = 6;
    private static final double REACH = 3.6;
    private static final double BREATH = 15;
    private static final double DASH_COST = 3;
    private static final double DASH_SPEED = 0.72;
    private static final int DASH_TICKS = 6;
    private static final int DASH_SAFE = 8;
    private static final int DASH_WAIT = 15;
    private static final int PARRY_TICKS = 5;

    private final double criticalShare;
    private double breath = BREATH;
    private long breathAt;
    private long dashUntil = NEVER;
    private long safeUntil = NEVER;
    private long dashReady;
    private double dashX;
    private double dashZ;
    private long parryUntil = NEVER;
    private long parryReady;
    private int swing = -1;
    private int swingTick;
    private int next;
    private long comboUntil;
    private int hits;
    private boolean critical;

    StrawHands(PlayerSim sim, double criticalShare) {
        super(sim);
        this.criticalShare = criticalShare;
    }

    /** What goes on by itself. True while a dash carries it, and it can do nothing else. */
    boolean busy() {
        if (sim.now >= breathAt) breath = Math.min(BREATH, breath + 0.15);
        if (sim.now < dashUntil) {
            sim.foe.carry(dashX, dashZ);
            return true;
        }
        if (swing >= 0) swings();
        return false;
    }

    double breath() { return breath; }

    @Override
    boolean canDash() { return breath >= DASH_COST && sim.now >= dashReady; }

    /** Ticks until the next dash, if there is breath for it. */
    long dashReady() { return dashReady; }

    boolean safe() { return sim.now < safeUntil; }

    @Override
    boolean dash(double ux, double uz) {
        if (!canDash()) return false;
        breath -= DASH_COST;
        breathAt = sim.now + 20;
        dashUntil = sim.now + DASH_TICKS;
        safeUntil = sim.now + DASH_SAFE;
        dashReady = sim.now + DASH_WAIT;
        lower();
        sim.putDown();
        dashX = ux * DASH_SPEED;
        dashZ = uz * DASH_SPEED;
        return true;
    }

    boolean canParry() { return sim.now >= parryReady; }

    void parry() {
        parryUntil = sim.now + PARRY_TICKS;
        parryReady = sim.now + 20;
        lower();
    }

    /** Leaves the swing where it was. */
    void lower() { swing = -1; }

    @Override
    boolean striking() { return swing >= 0; }

    @Override
    void attack(boolean held) {
        if (swing >= 0) return;
        swing = sim.now <= comboUntil ? next : 0;
        next = (swing + 1) % SWING_TICKS.length;
        swingTick = 0;
        critical = hits >= 3 && breath >= 4;
        if (critical) {
            breath -= 4;
            breathAt = sim.now + 20;
            hits = 0;
            swing = 2;
        }
    }

    private void swings() {
        swingTick++;
        if (swingTick == (critical ? CRITICAL_LANDS : SWING_LANDS[swing]) && sim.distance() < REACH) strike();
        if (swingTick >= (critical ? CRITICAL_TICKS : SWING_TICKS[swing])) {
            swing = -1;
            comboUntil = sim.now + 10;
        }
    }

    private void strike() {
        BlowKind kind = critical ? BlowKind.CRITICAL : BlowKind.COMBO;
        Answer answer = sim.foe.answer(sim.hit(kind, critical ? 0 : swing, swingTick, null));
        if (answer.result() != BlowResult.LANDS) {
            sim.tally.blocked++;
            swingTick -= 6;
            hits = 0;
            return;
        }
        if (answer.dodges()) return;
        sim.tally.landed++;
        sim.foe.hurt(sim.weapon.damage() * (critical ? criticalShare : SWING_SHARE[swing]), kind);
        if (!critical) hits++;
    }

    @Override
    void hurt() {
        hits = 0;
        lower();
    }

    @Override
    Defense first(boolean dash, boolean parry, boolean guard) { return DefenseRule.first(false, false, dash, parry, false); }

    @Override
    boolean protectedNow() { return safe(); }

    @Override
    boolean parries() { return sim.now <= parryUntil; }

    @Override
    void parried(Blow blow) {
        hits = 3;
        parryReady = sim.now + 10;
        sim.foe.parried(blow, Parry.NONE);
    }

    // What it knows nothing of.

    @Override
    boolean roll(double ux, double uz) { return false; }

    @Override
    void raiseGuard() {}

    @Override
    void tick() {}

    @Override
    void strikes() {}

    @Override
    boolean criticalReady() { return hits >= 3; }

    @Override
    long dashedAt() { return dashUntil - DASH_TICKS; }

    @Override
    int dashIn() { return (int) Math.max(0, dashReady - sim.now); }

    @Override
    void formBegan(boolean carries) {}

    @Override
    void dodged(Blow blow, long ago) {}
}
