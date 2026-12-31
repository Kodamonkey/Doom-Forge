package dev.doomforge.rival.core;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.StrikePosture;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.rival.core.Plan.Feet;

/**
 * Clavo in the duel of his bridge: he makes the same blow until he is answered as it asks, and then another one. Whoever cannot
 * is let through all the same, so nobody stays there. He never covers himself, and nothing he does wins.
 */
public final class ClavoMind extends Mind {
    /** Failures after which a round is over anyway. */
    public static final int TRIES = 3;
    /** Ticks with his sword down for whoever he has left with nothing. */
    public static final int MERCY_TICKS = 60;
    /** Between two rounds. */
    public static final int BOAST_TICKS = 80;
    public static final int BROKEN_TICKS = 60;
    /** He keeps at least this health until he sits down. */
    public static final float HEALTH_LEFT = 25;

    private static final float POSTURE = 100;
    /** What he keeps of it before the last round, and has again after somebody breaks him and does not finish: one parry. */
    private static final float POSTURE_KEPT = PostureTuning.defaults().parried();
    private static final double NEAR = 2.6;
    private static final double FAR = 4;
    private static final int PAUSE_LEAST = 14;
    private static final int PAUSE_MOST = 26;
    private static final int CRITICAL_STAGGER = 10;
    private static final int FOR_EVER = Integer.MAX_VALUE;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private final ClavoTuning tuning;
    private ClavoRound round;
    private int failures;
    private boolean earned;
    private float posture = POSTURE;
    private long attackAt;
    private long brokenUntil = NEVER;
    private long boastsUntil = NEVER;
    private long mercyUntil = NEVER;
    /** His attack is over and nobody has said yet how it went: whoever parried it still has their critical. */
    private boolean unjudged;
    private boolean ducked;
    private boolean parried;
    private boolean broke;

    public ClavoMind(ClavoTuning tuning, Chance chance, ClavoRound from, long now) {
        super(chance);
        this.tuning = tuning;
        begin(from, now);
    }

    /** The duel of somebody, from the round they had got to. */
    public void begin(ClavoRound from, long now) {
        round = from;
        failures = 0;
        posture = POSTURE;
        brokenUntil = NEVER;
        boastsUntil = NEVER;
        mercyUntil = NEVER;
        broke = false;
        clear();
        take(from == ClavoRound.SEATED ? Stance.SITTING : Stance.FREE, now, from == ClavoRound.SEATED ? FOR_EVER : 0);
        pause(now);
    }

    public ClavoRound round() { return round; }

    /** In this round. */
    public int failures() { return failures; }

    /** Whether the last round to end did because they did what it asked. */
    public boolean earned() { return earned; }

    @Override
    public float posture() { return posture / POSTURE; }

    private boolean broken(long now) { return now < brokenUntil; }

    // ---- What he does

    @Override
    protected Plan decide(long now, Senses s) {
        Plan stand = Plan.walk(Feet.STAND, NEAR, FAR);
        if (broken(now)) return stand;
        judge(now);
        if (round == ClavoRound.SEATED) {
            take(Stance.SITTING, now, FOR_EVER);
            return stand;
        }
        if (now < mercyUntil) {
            take(Stance.COURTESY, now, (int) (mercyUntil - now));
            return stand;
        }
        if (now < boastsUntil) {
            take(Stance.BOASTING, now, (int) (boastsUntil - now));
            return stand;
        }
        // Never round them: there is not the room for it on a bridge.
        Plan wait = s.distance() <= FAR ? stand : Plan.walk(Feet.CLOSE_IN, NEAR, FAR);
        if (s.shielded() || now < attackAt) return wait;
        Attack attack = ClavoBlows.attack(round, tuning);
        boolean near = s.distance() <= attack.opener().shape().reach() + attack.opener().advance() - 0.5;
        if (!near || !s.sees()) return Plan.walk(Feet.CLOSE_IN, NEAR, FAR);
        return s.clear() ? stand.strike(attack) : wait;
    }

    /** How his last blow went, once whoever answered it has had the time for all of it. */
    private void judge(long now) {
        boolean leftAlone = broke;
        if (broke) {
            broke = false;
            posture = POSTURE_KEPT;
        }
        if (!unjudged && !leftAlone) return;
        boolean done = round == ClavoRound.UNDER && ducked;
        boolean onTheWay = round == ClavoRound.FINISH && parried && !leftAlone;
        clear();
        if (done) {
            pass(true, now);
        } else if (!onTheWay && round != ClavoRound.SEATED && ++failures >= TRIES) {
            pass(false, now);
        }
    }

    private void clear() {
        unjudged = false;
        ducked = false;
        parried = false;
    }

    private void pass(boolean well, long now) {
        round = round.next();
        earned = well;
        failures = 0;
        // One parry breaks whoever did what the second round asked; the others need two.
        if (round == ClavoRound.FINISH) posture = Math.min(posture, well ? POSTURE_KEPT : 2 * POSTURE_KEPT);
        boastsUntil = round == ClavoRound.SEATED ? NEVER : now + BOAST_TICKS;
        clear();
    }

    @Override
    public void began(Attack attack, long now) {
        super.began(attack, now);
        clear();
    }

    @Override
    public void ended(boolean cut, long now) {
        unjudged = round != ClavoRound.SEATED;
        pause(now);
    }

    private void pause(long now) {
        attackAt = now + chance.between(PAUSE_LEAST, PAUSE_MOST);
    }

    @Override
    public void rest(long now) {
        super.rest(now);
        begin(round, now);
    }

    // ---- What is done to him

    /** One of his blows has gone over somebody who went low. */
    public void ducked() {
        ducked = true;
    }

    /** He has left somebody with nothing: he waits until they have what he gives back. */
    public void mercy(long now) {
        mercyUntil = now + MERCY_TICKS;
    }

    @Override
    public Answer answer(Hit hit, long now) {
        if (round == ClavoRound.SEATED) return Answer.LANDS;
        if (hit.kind() == BlowKind.REPULSION) return Answer.LANDS.cutting();
        if (hit.kind() != BlowKind.CRITICAL) {
            return hit.toll() == null || broken(now) ? Answer.LANDS : wear(hit.toll().bare(), now, Answer.LANDS);
        }
        if (broken(now)) {
            broke = false;
            pass(true, now);
            return Answer.LANDS;
        }
        if (round == ClavoRound.ON_TIME && parried) {
            wear(StrikePosture.afterParry(bare(hit)), now, Answer.LANDS);
            pass(true, now);
            return Answer.LANDS;
        }
        return wear(bare(hit), now, Answer.LANDS.staggered(CRITICAL_STAGGER));
    }

    private static float bare(Hit hit) {
        return hit.toll() != null ? hit.toll().bare() : PostureTuning.defaults().critical();
    }

    @Override
    public int parried(long now) { return parried(now, Parry.NONE); }

    @Override
    public int parried(long now, Parry how) {
        parried = true;
        return wear(PostureTuning.defaults().parried() * how.posture(), now, Answer.LANDS).stagger();
    }

    @Override
    public int stepped(long now, float amount) { return wear(amount, now, Answer.LANDS).stagger(); }

    private Answer wear(float amount, long now, Answer answer) {
        if (broken(now)) return answer;
        posture = Math.max(round == ClavoRound.FINISH ? 0 : POSTURE_KEPT, posture - amount);
        if (posture > 0) return answer;
        broke = true;
        brokenUntil = now + BROKEN_TICKS;
        take(Stance.BROKEN, now, BROKEN_TICKS);
        return answer.staggered(BROKEN_TICKS);
    }
}
