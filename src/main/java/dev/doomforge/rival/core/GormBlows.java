package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.WaveRing;

/** Everything he does to hurt, as data for the shared strikes. Distances are between centres. Ids name the poses of the client. */
public final class GormBlows {
    public static final String STOMP = "gorm_stomp";
    public static final String STOMP_AGAIN = "gorm_stomp_again";
    public static final String SWEEP = "gorm_sweep";
    public static final String SWEEP_BACK = "gorm_sweep_back";
    public static final String RAIN = "gorm_rain";
    public static final String CHARGE = "gorm_charge";

    /** The shock that leaves his foot. It dies before it crosses the whole hall. */
    public static final WaveRing WAVE = new WaveRing(11, 0.55);
    /** Feet higher than this are over his foot, too: one good jump clears the stomp and what comes out of it. */
    public static final double STOMP_HEIGHT = 0.6;
    public static final double STOMP_REACH = 3.4;
    public static final double SWEEP_REACH = 4.4;
    public static final double RUN_SPEED = 0.85;
    /** Enough to cross the hall from wall to wall. */
    public static final int RUN_TICKS = 30;
    /** For what is aimed at somebody far away: a blow that touches nobody by itself. */
    private static final BlowShape FAR = new BlowShape(BlowShape.Kind.NONE, 40, 0, BlowShape.WHOLE_BODY);

    private final float harm;

    public GormBlows(float harm) { this.harm = harm; }

    private Blow blow(String id, int windup, int recovery, double reach, float damage) {
        return Blow.of(id, windup, recovery, reach).damage(damage * harm).sweeps();
    }

    private Blow foot(String id, int windup, int recovery) {
        return blow(id, windup, recovery, STOMP_REACH, 11).power(BlowPower.STRONG)
                .shape(BlowShape.around(STOMP_REACH).upTo(STOMP_HEIGHT)).advance(0);
    }

    /** @param twice with the other foot after that: he is half broken and does not hold back */
    public Attack stomp(boolean twice) {
        return twice ? Attack.of(foot(STOMP, 24, 14), foot(STOMP_AGAIN, 18, 30)) : Attack.of(foot(STOMP, 24, 26));
    }

    private Blow arm(String id, int windup, int recovery) {
        return blow(id, windup, recovery, SWEEP_REACH, 10).shape(BlowShape.cone(SWEEP_REACH, 200)).advance(0.5);
    }

    public Attack sweep(boolean twice) {
        return twice ? Attack.of(arm(SWEEP, 19, 3), arm(SWEEP_BACK, 15, 28)) : Attack.of(arm(SWEEP, 19, 26));
    }

    public Attack rain() {
        return Attack.of(blow(RAIN, 26, 22, 1, 0).shape(FAR).advance(0));
    }

    public Attack charge() {
        return Attack.of(blow(CHARGE, 32, 34, 1, 14).charge(RUN_SPEED, RUN_TICKS).power(BlowPower.UNSTOPPABLE).lock(5));
    }

    /** What the shock along the floor does to those it catches. It is jumped, crossed with a dash or held with a guard. */
    public Blow wave() {
        return blow("gorm_wave", 1, 0, 1, 6).shape(BlowShape.none()).defences(true, false);
    }

    /** A ball of slag where it comes down. */
    public Blow ball() { return ground("gorm_slag", 7); }

    /** The embers it leaves, every time they bite. */
    public Blow embers() { return ground("gorm_embers", 2); }

    private Blow ground(String id, float damage) {
        return blow(id, 1, 0, 1, damage).shape(BlowShape.none()).power(BlowPower.UNSTOPPABLE);
    }
}
