package dev.doomforge.rival.core;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.StrikePosture;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.rival.core.Plan.Dodge;
import dev.doomforge.rival.core.Plan.Feet;

/**
 * How a knight fights: around its opponent, sword up, and in when it sees the moment. It stops and pays back whoever
 * only strikes; whoever reads it takes its posture away.
 */
public class KnightMind extends Mind {
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** The ring it walks around its opponent. */
    private static final double NEAR = 3;
    private static final double FAR = 4.6;
    /** The guard comes down this long after the last hit it stopped or saw coming. */
    private static final int CALM_TICKS = 10;
    /** Stopping hits further apart than this is not stopping them in a row. */
    private static final int IN_A_ROW_TICKS = 40;
    private static final int STEP_TICKS = 6;
    private static final double MOST_CHANCE = 0.95;
    private static final int FORGETS_TICKS = 100;
    /** Ticks it needs to have its sword free again after holding it up as long as it can. */
    private static final int ARMS_REST = 10;
    /** Whoever struck this recently is pressing it: they get the whole chain. */
    private static final int PRESSED_TICKS = 25;
    /** So long without being able to begin an attack, it thinks of another one. */
    private static final int IMPATIENT_TICKS = 80;
    /** What somebody who runs gains on it while its first slash warns, and a little more: it begins that much nearer. */
    private static final double HEAD_START = 3.3;
    private static final int CRITICAL_STAGGER = 10;
    /** A blow that lands sooner than this after it began is quicker than its eyes: daggers. */
    private static final int REACTION_TICKS = 3;

    private KnightTuning tuning;
    private final Posture posture;
    private Attack current;
    private Attack planned;
    private long plannedAt = NEVER;
    private long attackAt = NEVER;
    private long strongAt;
    private boolean lastWasRed;
    private long shineAt = NEVER;
    private boolean wantsToShine;
    private long stepAt = NEVER;
    private long punishAt = NEVER;
    private long chaseUntil = NEVER;
    /** Its opponent was out of its ring when it last looked. */
    private boolean far;
    private long guardSince = NEVER;
    private long guardAt = NEVER;
    private long lastBlock = NEVER;
    private int blocks;
    private boolean incoming;
    /** Hits it has taken since it last had the upper hand, not counting those it was helpless against. */
    private int taken;
    private long lastTaken = NEVER;
    /** With the new core, it is helpless because of a parry and no critical has reached it since. */
    private boolean openedByParry;
    /** A blow it owes: it comes before anything else. */
    private Attack owed;

    public KnightMind(KnightTuning tuning, Chance chance, long now) {
        super(chance);
        this.tuning = tuning;
        this.posture = new Posture(tuning.posture());
        this.strongAt = now + chance.between(tuning.strong().everyMin() / 2, tuning.strong().everyMax() / 2);
        pause(now);
    }

    public final KnightTuning tuning() { return tuning; }

    /** Other numbers from now on: another phase begins. */
    public final void retune(KnightTuning to) {
        tuning = to;
        posture.retune(to.posture());
        planned = null;
    }

    @Override
    public final float posture() { return posture.share(); }

    @Override
    protected void settle(long now) {
        super.settle(now);
        if (!helpless()) openedByParry = false;
        posture.tick(now);
    }

    @Override
    public void rest(long now) {
        super.rest(now);
        posture.restore();
        planned = null;
        owed = null;
        blocks = 0;
        pause(now);
    }

    @Override
    protected void held(long now, Senses s) { far = s.distance() > FAR; }

    @Override
    protected Plan decide(long now, Senses s) {
        if (now % 5 == 0) System.out.println("SPY sees " + Math.round(s.distance() * 10) / 10.0 + " " + stance() + " waits=" + (attackAt - now) + " now=" + now);
        far = s.distance() > FAR;
        Plan walk = Plan.walk(Feet.CIRCLE, NEAR, FAR);
        if (posture.broken(now)) return Plan.walk(Feet.STAND, NEAR, FAR);
        if (s.shielded()) return walk;
        if (owed != null) return strike(owed, now, s);
        if (fresh() && s.front() && s.within(tuning.guard().within()) && stance() != Stance.SHINING) {
            Plan answer = defend(now, s);
            if (answer != null) return answer;
        }
        boolean thrown = s.incoming() && !incoming;
        incoming = s.incoming();
        if (stance() == Stance.SHINING || stance() == Stance.STEP) return walk;
        if (thrown && s.front() && now >= guardAt && chance.of(tuning.guard().chance())) {
            raise(now, CALM_TICKS);
            return walk;
        }
        if (s.careless() && s.distance() < tuning.punish().within() && now >= punishAt && s.sees()) {
            return strike(KnightBlows.jab(tuning), now, s);
        }
        if (stance() == Stance.GUARD) {
            if (now - guardSince >= tuning.guard().longest()) {
                take(Stance.FREE, now, 0);
                guardAt = now + ARMS_REST;
                attackAt = Math.min(attackAt, now); // It has waited enough.
            } else if (pressed(now, CALM_TICKS) || s.incoming()) {
                take(Stance.GUARD, now, CALM_TICKS);
                return walk;
            }
        }
        if (wantsToShine && now >= shineAt && !pressed(now, CALM_TICKS) && !chases(now) && s.distance() < FAR + 1) {
            wantsToShine = false;
            shineAt = now + tuning.shine().every();
            attackAt = Math.max(attackAt, now + tuning.shine().ticks() + 2);
            take(Stance.SHINING, now, tuning.shine().ticks());
            return walk;
        }
        if (chases(now) && s.sees() && far) return Plan.walk(Feet.CHASE, NEAR, FAR);
        if (now < attackAt) return walk;
        if (planned == null || now - plannedAt > IMPATIENT_TICKS) {
            planned = choose(now, s);
            plannedAt = now;
        }
        return strike(planned, now, s);
    }

    @Override
    public void shelter(long now, Senses s) {
        super.shelter(now, s);
        if (!posture.broken(now) && s.front()) raise(now, CALM_TICKS);
    }

    /** What to do about a blow that has just begun; null if it does not see it in time. */
    private Plan defend(long now, Senses s) {
        KnightTuning.Guard g = tuning.guard();
        if (stance() == Stance.GUARD) {
            take(Stance.GUARD, now, CALM_TICKS);
            return null;
        }
        // Whoever only strikes teaches it when the next one comes.
        int lessons = now - lastTaken <= FORGETS_TICKS ? taken : 0;
        double seen = Math.min(MOST_CHANCE, g.chance() + lessons * g.learning());
        double luck = chance.next();
        if (luck < seen) {
            if (now < guardAt) return null;
            raise(now, CALM_TICKS);
            return Plan.walk(Feet.CIRCLE, NEAR, FAR);
        }
        if (luck < seen + g.stepChance() && now >= stepAt) {
            stepAt = now + g.stepEvery();
            take(Stance.STEP, now, STEP_TICKS);
            return Plan.walk(Feet.CIRCLE, NEAR, FAR).dodge(Dodge.ASIDE);
        }
        return null;
    }

    private void raise(long now, int ticks) {
        if (stance() != Stance.GUARD) guardSince = now;
        take(Stance.GUARD, now, ticks);
    }

    /** Goes in for this attack and begins it as soon as it reaches. */
    private Plan strike(Attack attack, long now, Senses s) {
        Blow first = attack.opener();
        // What reaches nobody by itself is a trick, and those were asked about the distance already.
        boolean near = first.shape().kind() == BlowShape.Kind.NONE
                || s.distance() <= first.shape().reach() + first.advance() - (chases(now) ? HEAD_START : 0.3);
        if (!near || !s.sees()) return Plan.walk(chases(now) ? Feet.CHASE : Feet.CLOSE_IN, NEAR, FAR);
        if (!s.clear()) return Plan.walk(Feet.CIRCLE, NEAR, FAR);
        if (stance() == Stance.GUARD) take(Stance.FREE, now, 0);
        return Plan.walk(Feet.STAND, NEAR, FAR).strike(attack);
    }

    /** Somebody has just struck it from afar, and it does not let them do it again. */
    private boolean chases(long now) { return now < chaseUntil; }

    /** The next attack. Another kind of knight may prefer others; its {@link #learn tricks} come first by themselves. */
    protected Attack choose(long now, Senses s) {
        Attack own = trick(now, s);
        if (own != null) return own;
        if (now >= strongAt) {
            // Never twice in a row, so among the others it has to be a little likelier.
            double red = tuning.strong().redShare() / Math.max(0.01, 1 - tuning.strong().redShare());
            return !lastWasRed && chance.of(red) ? KnightBlows.thrust(tuning)
                    : KnightBlows.strong(tuning, chance.of(0.5));
        }
        int longest = tuning.slashes().longest();
        return KnightBlows.chain(tuning, pressed(now, PRESSED_TICKS) ? longest : chance.between(1, longest));
    }

    @Override
    public void began(Attack attack, long now) {
        super.began(attack, now);
        current = attack;
        Blow first = attack.opener();
        if (first.power() != BlowPower.NORMAL) {
            strongAt = now + chance.between(tuning.strong().everyMin(), tuning.strong().everyMax());
            lastWasRed = first.power() == BlowPower.UNSTOPPABLE;
        }
        if (first.id().equals(KnightBlows.JAB)) punishAt = now + tuning.punish().every();
        if (attack == owed) owed = null;
        if (attack == planned) planned = null;
        blocks = 0;
    }

    @Override
    public void ended(boolean cut, long now) {
        current = null;
        pause(now);
    }

    private void pause(long now) {
        attackAt = now + chance.between(tuning.slashes().pauseMin(), tuning.slashes().pauseMax());
        wantsToShine = chance.of(tuning.shine().chance());
    }

    /** Making a blow that nothing stops. */
    private boolean unstoppable() {
        return current != null && current.opener().power() == BlowPower.UNSTOPPABLE;
    }

    @Override
    public Answer answer(Hit hit, long now) {
        System.out.println("SPY hit " + hit.kind() + " far=" + far + " chases=" + chases(now) + " stance=" + stance() + " age=" + hit.age() + " now=" + now);
        PostureTuning p = tuning.posture();
        if ((far || chases(now)) && hit.kind().thrown()) chaseUntil = now + tuning.punish().chase();
        if (posture.broken(now)) return Answer.LANDS;
        if (stance() == Stance.STEP && hit.byHand()) return Answer.DODGED;
        boolean late = hit.age() > 0 && hit.age() < REACTION_TICKS && now - hit.age() <= guardSince;
        boolean covered = stance().covers() && hit.front() && !(late && stance() == Stance.GUARD);
        if (covered && stance() == Stance.SHINING && hit.byHand() && hit.kind() != BlowKind.PLUNGE
                && stanceAge(now) - hit.age() >= tuning.shine().parryFrom()) {
            owed = KnightBlows.reply(tuning);
            take(Stance.GUARD, now, tuning.slashes().firstWindup());
            guardSince = now;
            return Answer.PARRIED;
        }
        return switch (hit.kind()) {
            case SECOND_EDGE -> covered ? Answer.BLOCKED : Answer.LANDS;
            case COMBO, DASH_HIT, ROLL_HIT, FORM, PLUNGE, ARCANE_CUT -> {
                if (!covered) {
                    if (!helpless()) {
                        taken = now - lastTaken <= FORGETS_TICKS ? taken + 1 : 1;
                        lastTaken = now;
                    }
                    yield hit.toll() == null ? open() : wear(hit.toll().bare(), now, open());
                }
                yield stop(hit.toll() != null ? hit.toll().covered()
                        : p.hit() * weight(hit.weapon()) * (hit.index() >= 2 ? p.lastHit() / p.hit() : 1), now, Answer.BLOCKED);
            }
            case CRITICAL -> {
                if (covered) {
                    take(Stance.FREE, now, 0);
                    yield wear(hit.toll() != null ? hit.toll().covered() : p.guardedCritical(), now, Answer.LANDS);
                }
                float cost = hit.toll() != null ? hit.toll().bare() : p.critical();
                if (openedByParry) cost = StrikePosture.afterParry(cost);
                openedByParry = false;
                yield wear(cost, now, unstoppable() ? Answer.LANDS : Answer.LANDS.staggered(CRITICAL_STAGGER));
            }
            case REPULSION -> {
                Answer pushed = unstoppable() ? Answer.LANDS : Answer.LANDS.cutting();
                yield covered ? wear(p.repulsion(), now, pushed) : pushed;
            }
            case BOLT -> covered ? stop(p.bolt(), now, Answer.BLOCKED) : open();
            case CHARGED_BOLT -> covered ? stop(p.chargedBolt(), now, Answer.BLOCKED) : open();
            case CONVERGENCE -> covered ? stop(p.convergence(), now, Answer.BLOCKED.letting(1 / 3f))
                    : p.bareConvergence() > 0 ? wear(p.bareConvergence(), now, open()) : open();
        };
    }

    private Answer open() {
        blocks = 0;
        return Answer.LANDS;
    }

    private float weight(WeaponKind weapon) {
        return switch (weapon) {
            case NORMAL -> 1;
            case HEAVY -> tuning.posture().heavy();
            case LIGHT -> tuning.posture().light();
        };
    }

    /** One more on the guard. */
    private Answer stop(float cost, long now, Answer answer) {
        blocks = now - lastBlock <= IN_A_ROW_TICKS ? blocks + 1 : 1;
        lastBlock = now;
        take(Stance.GUARD, now, CALM_TICKS);
        Answer after = wear(cost, now, answer);
        if (after.stagger() == 0 && blocks >= tuning.guard().blocksToReply()) {
            blocks = 0;
            owed = KnightBlows.chain(tuning, 1);
        }
        return after;
    }

    private Answer wear(float amount, long now, Answer answer) {
        return posture.lose(amount, now) ? shatter(now, answer) : answer;
    }

    private Answer shatter(long now, Answer answer) {
        int ticks = tuning.posture().brokenTicks();
        owed = null;
        planned = null;
        blocks = 0;
        take(Stance.BROKEN, now, ticks);
        return answer.staggered(ticks);
    }

    @Override
    public int parried(long now) { return parried(now, Parry.NONE); }

    @Override
    public int parried(long now, Parry how) {
        owed = null;
        taken = 0;
        openedByParry = how != Parry.NONE;
        return wear(tuning.posture().parried() * how.posture(), now, Answer.LANDS).stagger();
    }

    @Override
    public int stepped(long now, float posture) { return wear(posture, now, Answer.LANDS).stagger(); }

    /** Whether this answer left it without posture. For the sound and the sparks. */
    public final boolean broken(long now) { return posture.broken(now); }

    /** Whether a blow by hand stopped now would be thrown back. */
    public final boolean turnsBack(long now) {
        return stance() == Stance.SHINING && stanceAge(now) >= tuning.shine().parryFrom();
    }
}
