package dev.doomforge.rival.core;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.rival.core.Plan.Dodge;
import dev.doomforge.rival.core.Plan.Feet;

/**
 * How an arcanist fights: from afar, with the magic of the player. It has one answer for each thing that comes near,
 * and each one takes a while to come back: whoever makes it spend them has it at their mercy.
 */
public class ArcanistMind extends Mind {
    private static final long NEVER = Long.MIN_VALUE / 2;
    private static final int STEP_TICKS = 6;
    private static final int LEAP_TICKS = 12;
    /** Hits further apart than this are not in a row. */
    private static final int IN_A_ROW_TICKS = 40;
    /** After pushing somebody away it makes room for this long. */
    private static final int WITHDRAW_TICKS = 40;
    private static final int CRITICAL_STAGGER = 20;
    private static final int REPULSION_STAGGER = 10;
    private static final float HEAVY_HIT = 3f;
    /** Ticks the usual blow of a sword takes to land. */
    private static final double COMMON_BLOW = 3;
    /** It only takes its time to charge with its opponent no nearer than this many blocks less than it likes. */
    private static final double ROOM = 2.5;

    private ArcanistTuning tuning;
    private long boltAt;
    private long chargedAt;
    private long aegisAt = NEVER;
    private long repulsionAt = NEVER;
    private long leapAt = NEVER;
    private long stepAt = NEVER;
    private long withdrawUntil = NEVER;
    private int close;
    /** In a row; one of a greatsword is worth more. */
    private float hits;
    private long lastHit = NEVER;
    private boolean mustLeap;

    public ArcanistMind(ArcanistTuning tuning, Chance chance, long now) {
        super(chance);
        this.tuning = tuning;
        ready(now);
    }

    private void ready(long now) {
        boltAt = now + 10;
        chargedAt = now + chance.between(tuning.bolts().chargedEveryMin() / 2, tuning.bolts().chargedEveryMax() / 2);
    }

    public final ArcanistTuning tuning() { return tuning; }

    /** Other numbers from now on: another phase begins. */
    public final void retune(ArcanistTuning to) { tuning = to; }

    @Override
    public void rest(long now) {
        super.rest(now);
        ready(now);
        mustLeap = false;
        hits = 0;
        close = 0;
    }

    @Override
    protected Plan decide(long now, Senses s) {
        ArcanistTuning.Bolts b = tuning.bolts();
        Plan walk = Plan.walk(feet(now, s), b.near(), b.far());
        held(now, s);
        if (s.shielded() || stance() == Stance.STEP || stance() == Stance.RETREAT) return walk;
        if (mustLeap && !s.cornered()) {
            mustLeap = false;
            leapAt = now + tuning.escape().every();
            take(Stance.RETREAT, now, LEAP_TICKS);
            boltAt = now; // With room again, whoever runs straight at it gets one in the face.
            return walk.dodge(Dodge.BACK);
        }
        if (s.incoming() && now >= aegisAt) return cover(now, walk);
        if (fresh() && s.within(tuning.aegis().within())) {
            if (now >= aegisAt && s.front()) return cover(now, walk);
            if (now >= stepAt && chance.of(tuning.escape().stepChance() * s.lands() / COMMON_BLOW)) {
                stepAt = now + tuning.escape().stepEvery();
                take(Stance.STEP, now, STEP_TICKS);
                return walk.dodge(Dodge.ASIDE);
            }
        }
        if (stance() == Stance.AEGIS || !s.clear()) return walk;
        Attack next = choose(now, s);
        return next == null ? walk : walk.strike(next);
    }

    @Override
    public void shelter(long now, Senses s) {
        super.shelter(now, s);
        if (s.incoming() && now >= aegisAt) cover(now, null);
    }

    private Plan cover(long now, Plan walk) {
        aegisAt = now + tuning.aegis().every();
        take(Stance.AEGIS, now, tuning.aegis().ticks());
        return walk;
    }

    private Feet feet(long now, Senses s) {
        if (!s.sees()) return Feet.CLOSE_IN;
        if (s.distance() < tuning.bolts().near() || now < withdrawUntil) return s.cornered() ? Feet.STAND : Feet.BACK_OFF;
        return Feet.CIRCLE;
    }

    /** The next spell, or null for none yet. Its {@link #learn tricks} come first. */
    protected Attack choose(long now, Senses s) {
        if (!s.sees()) return null;
        if (close > tuning.repulsion().patience() && now >= repulsionAt) return ArcanistBlows.repulsion(tuning);
        if (s.distance() <= tuning.palm().reach() + 0.2 && s.front()) return ArcanistBlows.palm(tuning);
        Attack own = trick(now, s.distance());
        if (own != null) return own;
        if (s.distance() > tuning.bolts().far() + 6) return null;
        if (now >= chargedAt && (s.distance() > tuning.bolts().near() - ROOM || s.cornered())) return ArcanistBlows.charged(tuning);
        boolean room = s.distance() > s.reach() || s.cornered();
        return now >= boltAt + (room ? 0 : tuning.bolts().every()) ? ArcanistBlows.bolt(tuning) : null;
    }

    @Override
    public void began(Attack attack, long now) {
        super.began(attack, now);
        ArcanistTuning.Bolts b = tuning.bolts();
        switch (attack.blows().getFirst().id()) {
            case ArcanistBlows.BOLT -> boltAt = now + b.every();
            case ArcanistBlows.CHARGED -> {
                chargedAt = now + chance.between(b.chargedEveryMin(), b.chargedEveryMax());
                boltAt = now + b.every();
            }
            case ArcanistBlows.REPULSION -> {
                repulsionAt = now + tuning.repulsion().every();
                close = 0;
            }
            default -> { }
        }
    }

    /** Its push has gone off: now it makes room. */
    public final void pushed(long now) {
        withdrawUntil = now + WITHDRAW_TICKS;
        boltAt = now;
    }

    /** Its patience with whoever stays close does not wait for its hands to be free. */
    @Override
    protected void held(long now, Senses s) {
        close = s.distance() < tuning.repulsion().within() ? close + 1 : 0;
    }

    @Override
    public void ended(boolean cut, long now) {
    }

    @Override
    public Answer answer(Hit hit, long now) {
        if (stance() == Stance.STEP && hit.byHand()) return Answer.DODGED;
        boolean covered = stance() == Stance.AEGIS && hit.front();
        return switch (hit.kind()) {
            case REPULSION -> hurt(hit, now, Answer.LANDS.staggered(REPULSION_STAGGER));
            case CRITICAL -> covered ? Answer.BLOCKED : hurt(hit, now, Answer.LANDS.staggered(CRITICAL_STAGGER));
            case SECOND_EDGE -> covered ? Answer.BLOCKED : Answer.LANDS;
            default -> covered ? Answer.BLOCKED : hurt(hit, now, Answer.LANDS);
        };
    }

    private Answer hurt(Hit hit, long now, Answer answer) {
        float weight = hit.weapon() == WeaponKind.HEAVY ? HEAVY_HIT : 1;
        hits = now - lastHit <= IN_A_ROW_TICKS ? hits + weight : weight;
        lastHit = now;
        if (hits >= tuning.escape().hits() && now >= leapAt) {
            hits = 0;
            mustLeap = true;
            return answer.cutting(); // It drops whatever it was casting to get away.
        }
        return answer;
    }
}
