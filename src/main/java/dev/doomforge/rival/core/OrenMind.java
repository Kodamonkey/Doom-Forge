package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.BlowKind;

/**
 * How Oren fights: as a knight, but with honour. He leaves whoever is getting up alone, and once he is badly hurt he
 * swears: for a while each parry takes twice the posture from him and stopping his blows costs twice.
 */
public final class OrenMind extends KnightMind {
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** Where he stands while he waits for somebody to get up. */
    private static final double ASIDE_NEAR = 3.6;
    private static final double ASIDE_FAR = 5.2;
    /** Beyond this nobody would see him swear. */
    private static final double SWEARS_WITHIN = 10;
    private static final int COURTESY_TICKS = 3;

    private final OrenTuning numbers;
    private float health = 1;
    private boolean spares;
    private boolean swearing;
    /** The ceremony is over and he has not got up yet. */
    private boolean kneeling;
    private boolean sworn;
    private long oathUntil = NEVER;
    private long againAt = NEVER;
    private long fourAt;

    public OrenMind(OrenTuning numbers, Chance chance, long now) {
        super(numbers.knight(), chance, now);
        this.numbers = numbers;
        fourAt = now + chance.between(numbers.four().everyMin() / 2, numbers.four().everyMax() / 2);
    }

    public OrenTuning numbers() { return numbers; }

    /**
     * What he knows on top of what he sees, told before each thought.
     *
     * @param health from 0 to 1
     * @param down   his opponent has no guard left, reels or has just come back: he waits for them
     */
    public void told(float health, boolean down) {
        this.health = health;
        spares = down;
    }

    /** The oath holds. */
    public boolean sworn(long now) { return sworn && now < oathUntil; }

    /** The ceremony, until the sword goes in: nothing reaches him. */
    public boolean swearing() { return swearing; }

    /** The sword is in the ground: it begins. */
    public void swear(long now) {
        swearing = false;
        kneeling = true;
        hold(now + numbers.oath().ticks());
    }

    private void hold(long until) {
        sworn = true;
        oathUntil = until;
        fourAt = Math.min(fourAt, until);
        retune(numbers.sworn());
    }

    private void release() {
        sworn = false;
        retune(numbers.knight());
    }

    /** Ticks left of the oath, or 0. */
    public int oathLeft(long now) { return sworn(now) ? (int) (oathUntil - now) : 0; }

    /** Ticks until he may swear again; 0 if he never has, or already may. */
    public int oathWait(long now) { return (int) Math.clamp(againAt - now, 0, numbers.oath().again()); }

    /** As he was when he was saved. */
    public void restore(int left, int wait, long now) {
        if (left > 0) hold(now + Math.min(left, numbers.oath().ticks()));
        if (wait > 0) againAt = now + Math.min(wait, numbers.oath().again());
    }

    @Override
    protected void settle(long now) {
        super.settle(now);
        if (sworn && now >= oathUntil) {
            release();
            againAt = now + numbers.oath().again();
        }
    }

    @Override
    public void rest(long now) {
        super.rest(now);
        if (sworn) release();
        swearing = false;
        kneeling = false;
        spares = false;
        againAt = NEVER;
    }

    @Override
    protected Plan decide(long now, Senses s) {
        if (broken(now) || s.shielded()) return super.decide(now, s);
        if (spares) {
            take(Stance.COURTESY, now, COURTESY_TICKS);
            return Plan.walk(Plan.Feet.CIRCLE, ASIDE_NEAR, ASIDE_FAR);
        }
        if (health <= numbers.oath().from() && !sworn(now) && now >= againAt && s.sees() && s.clear()
                && s.distance() < SWEARS_WITHIN) {
            take(Stance.FREE, now, 0);
            return Plan.walk(Plan.Feet.STAND, ASIDE_NEAR, ASIDE_FAR).strike(OrenBlows.oath(numbers));
        }
        return super.decide(now, s);
    }

    @Override
    protected Attack choose(long now, Senses s) {
        if (now < fourAt) return super.choose(now, s);
        int wait = chance.between(numbers.four().everyMin(), numbers.four().everyMax());
        fourAt = now + (sworn(now) ? wait / 2 : wait);
        return OrenBlows.four(numbers);
    }

    @Override
    public void began(Attack attack, long now) {
        super.began(attack, now);
        swearing = attack.blows().getFirst().id().equals(OrenBlows.OATH);
    }

    @Override
    public void ended(boolean cut, long now) {
        super.ended(cut, now);
        swearing = false;
        kneeling = false;
    }

    @Override
    public Answer answer(Hit hit, long now) {
        if (swearing) return Answer.BLOCKED;
        return super.answer(hit.kind() == BlowKind.FORM ? hit : hit.withoutToll(), now); // He keeps his own prices.
    }

    /** The share of a hit that hurts him: all of it once he is on his knees, which is what a parry is for. */
    public float takes(long now) { return broken(now) || kneeling ? 1 : numbers.plate(); }

    /** For how many ticks he lets himself be staggered. */
    public int reels(int ticks, long now) {
        if (swearing) return 0;
        return broken(now) ? ticks : Math.round(ticks * numbers.steady());
    }
}
