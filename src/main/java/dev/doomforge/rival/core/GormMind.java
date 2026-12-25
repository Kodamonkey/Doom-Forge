package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.rival.core.Plan.Feet;

/**
 * How the colossus thinks: he walks at whoever is there and brings a foot or an arm down on them; from afar he makes
 * slag rain or runs them over. He never looks where he runs, and that is how he is beaten.
 */
public final class GormMind extends Mind {
    public enum Move { STOMP, SWEEP, RAIN, CHARGE }

    /** Charges after which he breaks down by himself once there is nothing left to run into. */
    public static final int CHARGES_TO_BREAK = 3;
    /** Below this part of his health the slag runs loose: every blow has a second one. */
    public static final double LOOSE = 0.5;
    /** Ticks between the last thing that falls and a blow that has to be avoided, too. */
    public static final int CLEARANCE = 10;
    private static final double CLOSE = 2.3;
    private static final double MELEE = 3.8;
    private static final double RUNS_FROM = 5;
    private static final double RUNS_TO = 26;
    private static final double RAINS_FROM = 4;

    private final GormBlows blows;
    private final int openTicks;
    private boolean loose;
    private boolean brought;
    private int charges;
    private long nextAt;
    private long runAt;
    private long rainAt;
    /** Until when balls fall, and until when what they leave burns. */
    private long ballsUntil;
    private long embersUntil;
    private Move last;
    private int repeated;
    private Move now;
    /** He gets up stamping: whoever stayed to strike once too often pays for it. */
    private boolean rises;

    public GormMind(GormTuning tuning, Chance chance, long now) {
        super(chance);
        blows = new GormBlows(tuning.harm());
        openTicks = tuning.openTicks();
        rest(now);
    }

    public GormBlows blows() { return blows; }

    public boolean loose() { return loose; }

    /** Told every tick how much health he has left, from 0 to 1. */
    public void feel(double health) { loose |= health <= LOOSE; }

    /** He is on his knees, with the core in sight. */
    public boolean open() { return stance() == Stance.BROKEN; }

    @Override
    public void rest(long now) {
        super.rest(now);
        loose = false;
        charges = 0;
        rises = false;
        last = null;
        repeated = 0;
        nextAt = now + 10;
        runAt = now + chance.between(60, 100);
        rainAt = now + chance.between(140, 220);
        ballsUntil = embersUntil = now;
    }

    @Override
    protected Plan decide(long now, Senses s) {
        if (open()) return Plan.walk(Feet.STAND, 0, 0);
        Plan walk = Plan.walk(s.distance() > CLOSE || !s.sees() ? Feet.CLOSE_IN : Feet.STAND, 0, 0);
        if (now < nextAt || !s.clear()) return walk;
        Move move = choose(now, s);
        return move == null ? walk : Plan.walk(Feet.STAND, 0, 0).strike(attack(move));
    }

    private Attack attack(Move move) {
        this.now = move;
        return switch (move) {
            case STOMP -> blows.stomp(loose && !rises);
            case SWEEP -> blows.sweep(loose);
            case RAIN -> blows.rain();
            case CHARGE -> blows.charge();
        };
    }

    private Move choose(long now, Senses s) {
        double d = s.distance();
        if (rises && d <= MELEE + 1) return Move.STOMP;
        rises = false;
        if (d >= RUNS_FROM && d <= RUNS_TO && s.sees() && !s.shielded() && now >= runAt
                && now + blows.charge().firstImpact() >= embersUntil + CLEARANCE) {
            return Move.CHARGE;
        }
        if (now >= rainAt && (d >= RAINS_FROM || !s.sees())) return Move.RAIN;
        if (d > MELEE || !s.sees() || s.shielded()) return null;
        Move move = !s.front() ? Move.STOMP : chance.of(0.5) ? Move.STOMP : Move.SWEEP;
        if (move == last && repeated >= 2 && s.front()) move = move == Move.STOMP ? Move.SWEEP : Move.STOMP;
        return now + attack(move).firstImpact() >= ballsUntil + CLEARANCE ? move : null;
    }

    @Override
    public void began(Attack attack, long now) {
        super.began(attack, now);
        repeated = this.now == last ? repeated + 1 : 1;
        last = this.now;
        rises = false;
        if (last == Move.RAIN) {
            ballsUntil = now + attack.firstImpact() + GormRain.lasts(loose);
            embersUntil = ballsUntil + GormRain.EMBERS;
            rainAt = embersUntil + chance.between(100, 180);
        } else if (last == Move.CHARGE) {
            brought = false;
            runAt = now + attack.lastImpact() + chance.between(150, 220);
        }
    }

    /** He has run into a pillar and brought it down. Returns the ticks he stays on his knees. */
    public int crashed(long now) {
        brought = true;
        return give(now);
    }

    /**
     * A charge has ended without a pillar.
     *
     * @param left pillars that still stand
     * @return ticks he stays on his knees, or 0
     */
    public int missed(int left, long now) {
        if (brought || left > 0 || ++charges < CHARGES_TO_BREAK) return 0;
        return give(now);
    }

    private int give(long now) {
        charges = 0;
        rises = true;
        take(Stance.BROKEN, now, openTicks);
        nextAt = now + openTicks + 4;
        runAt = Math.max(runAt, now + openTicks + chance.between(120, 180));
        return openTicks;
    }

    @Override
    public void ended(boolean cut, long now) {
        nextAt = Math.max(nextAt, now + (loose ? chance.between(4, 12) : chance.between(10, 20)));
    }

    /** Nothing makes him flinch: how much of it gets through is a matter of his crust. */
    @Override
    public Answer answer(Hit hit, long now) { return Answer.LANDS; }
}
