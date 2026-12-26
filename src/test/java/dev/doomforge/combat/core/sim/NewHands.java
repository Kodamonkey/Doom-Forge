package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Cut;
import dev.doomforge.combat.core.CutMatrix;
import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.CutMatrix.Doing;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.core.StrikeOrder;
import dev.doomforge.combat.core.StrikeWindow;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.mobility.core.DashRun;
import dev.doomforge.mobility.core.DashStep;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.PerfectStep;
import dev.doomforge.mobility.core.Push;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.stamina.core.StaminaState;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The rules of the new core, with what the Arena brings: combo on the beat, strikes of the dash and the roll, direct
 * critical, perfect parry and perfect step. Judged as the player's own game does, without the slack of the server.
 */
final class NewHands extends Hands {
    /** The low body of a roll (nucleo.md, 7), in ticks from its start and in blocks. */
    private static final int LOW_FROM = 1;
    private static final int LOW_TO = 4;
    private static final double LOW_HEIGHT = 0.6;
    /** What the direct critical covers by itself. */
    private static final double CRITICAL_ADVANCE = 1.5;
    private static final int KEPT = 6;

    private static final int ROLL_TICKS = Push.ROLL.size();
    /** The rival is one, and its id in the hits is this. */
    private static final int FOE = 1;

    private final Rewards pays;
    private final MoveTable table;
    private final Set<Move> moves;
    private final MobilityState body = new MobilityState();
    private final DashRun run = new DashRun();
    private final Push push = new Push();
    private final StrikeWindow dashStrike = new StrikeWindow();
    private final StrikeWindow rollStrike = new StrikeWindow();
    private long rollAt = -100;
    /** A dash took its place. */
    private boolean rollCut;
    /** The dash in progress, or the last one, dodged a blow at the last moment. */
    private boolean perfect;
    private boolean headOn;
    /** The push in progress goes for the rival wherever it is. */
    private boolean chases;

    private Action feet;
    private Dir feetTo;
    private long feetAt;
    private boolean guardAsked;
    private boolean clicked;
    private boolean held;

    /** The player's strike was parried. */
    private boolean deflected;
    private long brokenAt;
    private long openUntil = -100;
    /** The critical of this loss of posture is spent. */
    private boolean brokenSpent;

    NewHands(PlayerSim sim) {
        super(sim);
        pays = sim.rules.rewards();
        table = MoveTable.of(sim.weapon.kind(), sim.combos, sim.criticals.hit());
        moves = EnumSet.copyOf(table.moves());
        moves.retainAll(StrikeChoice.ARENA);
    }

    // The keys.

    @Override
    void attack(boolean held) {
        clicked = true;
        this.held = held;
    }

    @Override
    boolean dash(double ux, double uz) { return move(Action.DASH, ux, uz); }

    @Override
    boolean roll(double ux, double uz) { return move(Action.ROLL, ux, uz); }

    private boolean move(Action what, double ux, double uz) {
        sim.tally.asked++;
        if (!breath.covers(what == Action.DASH ? dashCost() : pays.rollCost())) {
            sim.tally.tired++;
            return false;
        }
        feet = what;
        feetTo = new Dir(ux, uz);
        feetAt = sim.now;
        return true;
    }

    @Override
    void raiseGuard() {
        if (guardHeld()) return;
        sim.tally.asked++;
        sim.tally.actions++;
        guardAsked = true;
    }

    @Override
    boolean guardHeld() { return guardAsked || guard.held(); }

    @Override
    void lowerGuard() {
        guardAsked = false;
        guard.hold(false);
    }

    @Override
    long dashedAt() { return Math.max(-100, body.lastDashStart()); }

    @Override
    int dashIn() {
        return perfect || !body.groundDashTooSoon(sim.now, mobility, 0) ? 0
                : (int) (mobility.groundDashCooldownTicks() - (sim.now - dashedAt()));
    }

    @Override
    boolean protectedNow() { return body.invulnerableAt(sim.now); }

    @Override
    double height() {
        long at = sim.now - rollAt;
        return !rollCut && at >= LOW_FROM && at <= LOW_TO ? LOW_HEIGHT : PlayerSim.TALL;
    }

    // A tick.

    @Override
    void tick() {
        if (sim.mind.stance() != Stance.BROKEN) brokenSpent = false;
        moveFeet();
        boolean replaced = raise() || clicked;
        if (dashing() || rolling()) combo.remember(sim.now);
        strikeOrder();
        List<ComboEvent> events = combo.tick(sim.now, busyFeet(), sim.combos, false);
        boolean critical = events.stream().anyMatch(e -> e.type() == ComboEvent.Type.STARTED && e.critical());
        for (ComboEvent e : events) {
            switch (e.type()) {
                case STARTED -> started(e);
                case IMPACT, ACTIVE -> {
                    if (e.type() == ComboEvent.Type.IMPACT && !e.critical()) {
                        blades.follows(Math.max(0, e.hit()), new HitSpec(1, 1, combo.spec().damage(), 0));
                    }
                    strike(e);
                }
                case CANCELLED -> push.reset();
                case DROPPED -> sim.tally.unanswered += replaced || critical || e.critical() ? 0 : 1;
                case ENDED -> { }
            }
        }
        blades.tick();
        guard.update(sim.now, heldBack(), striking(), sim.guards);
        streak.tick(sim.now, sim.criticals);
        breath.tick(!guard.stance(), sim.stamina);
        carry();
    }

    private boolean dashing() { return body.dashPushActive(sim.now, mobility); }

    private boolean rolling() { return !rollCut && sim.now - rollAt < ROLL_TICKS; }

    /** On which tick the matrix lets this out of what the player is doing; never, for a press that is lost. */
    private long comesOut(Action action) {
        if (guard.broken(sim.now)) {
            Cut cut = CutMatrix.of(deflected ? Doing.DEFLECTED : Doing.GUARD_BROKEN, action);
            if (cut.lost()) return Long.MAX_VALUE;
            return deflected ? combo.hitStart() + cut.from(combo.spec(), false)
                    : brokenAt + cut.from(0, 0, sim.guards.breakTicks());
        }
        if (rolling()) return rollAt + CutMatrix.of(Doing.ROLL, action).from(0, ROLL_TICKS, ROLL_TICKS);
        if (dashing()) {
            return dashedAt() + CutMatrix.of(dash(), action).from(0, mobility.dashTicks(), mobility.dashTicks());
        }
        if (!combo.active()) return sim.now;
        boolean critical = combo.move() == Move.CRITICAL;
        Doing doing = combo.landed() ? critical ? Doing.CRITICAL_LANDED : Doing.HIT_LANDED
                : critical ? Doing.CRITICAL_WINDUP : Doing.HIT_WINDUP;
        return combo.hitStart() + CutMatrix.of(doing, action).from(combo.spec(), combo.timed());
    }

    private Doing dash() { return perfect ? Doing.PERFECT_DASH : Doing.GROUND_DASH; }

    private void moveFeet() {
        if (feet == null) return;
        boolean rolls = feet == Action.ROLL;
        long out = comesOut(feet);
        if (sim.now - feetAt > KEPT || out == Long.MAX_VALUE) {
            feet = null;
            sim.tally.unanswered++;
            return;
        }
        if (rolls && sim.shoved.aloft()) return; // Nobody rolls in the air: it is kept.
        boolean rested = rolls ? sim.now - rollAt >= CutMatrix.of(Doing.ROLL, Action.ROLL).ticks() : dashIn() == 0;
        if (sim.now < out || !rested || !blades.canCut()) return;
        feet = null;
        blades.cutByFeet();
        sim.tally.actions++;
        combo.cutByFeet(sim.now);
        run.reset();
        push.reset();
        if (rolls) {
            breath = new StaminaState(breath.amount() - pays.rollCost(), breath.regenDelay()); // It does not hold it back.
            rollAt = sim.now;
            rollCut = false;
            rollStrike.open(sim.now, ROLL_TICKS);
            push.start(feetTo, Push.ROLL);
            chases = false;
        } else {
            breath.spend(dashCost(), sim.stamina);
            rollCut = true;
            perfect = false;
            dashFromX = sim.x;
            dashFromZ = sim.z;
            headOn = feetTo.x() * (sim.fx - sim.x) + feetTo.z() * (sim.fz - sim.z) > 0.5 * sim.distance();
            body.record(MobilityMove.DASH, sim.now, mobility, true);
            dashStrike.open(sim.now, mobility.dashTicks());
            run.start(feetTo, mobility.dashTicks());
        }
    }

    /** True if the guard has just cut what the player was doing. */
    private boolean raise() {
        if (!blades.canCut()) return false;
        if (guard.opensKept(sim.now, sim.guards, false)) {
            blades.cutByGuard();
            combo.cutByGuard(sim.now);
            return true;
        }
        // While it is broken the guard itself keeps the press.
        if (!guardAsked || !guard.broken(sim.now) && sim.now < comesOut(Action.GUARD)) return false;
        guardAsked = false;
        boolean broken = guard.broken(sim.now);
        guard.pressPerfect(sim.now, sim.guards, false);
        if (broken) return false;
        blades.cutByGuard();
        combo.cutByGuard(sim.now);
        body.endIFrames(sim.now);
        held = false;
        return true;
    }

    private void strikeOrder() {
        clicked = clicked && !blades.press(dashing() || rolling()) && !blades.active();
        if (clicked) {
            boolean waiting = combo.buffered();
            if (!waiting) sim.tally.asked++;
            combo.press(sim.now, ++seq, StrikeOrder.of(choose()), busyFeet(), table, sim.combos, false);
            if (waiting) combo.choose(choose());
        } else if (combo.buffered()) {
            combo.choose(choose());
        }
        clicked = false;
        boolean finish = held && combo.active() && combo.move() != Move.CRITICAL && streak.charged(sim.criticals)
                && breath.covers(sim.criticals.cost());
        if (finish) combo.awaitCritical(table.spec(Move.CRITICAL, 0), ++seq); else combo.awaitCritical(null, 0);
    }

    private Move choose() {
        StrikeChoice.Facts f = new StrikeChoice.Facts();
        f.moves = moves;
        f.held = held;
        f.brokenAt = sim.mind.stance() == Stance.BROKEN && !brokenSpent ? sim.distance() : Double.POSITIVE_INFINITY;
        f.open = open() && sim.distance() <= PlayerSim.REACH + BlowShape.PLAYER_HALF_WIDTH + CRITICAL_ADVANCE;
        f.sinceDash = dashStrike.since(sim.now);
        f.sinceRoll = rollStrike.since(sim.now);
        f.streakFull = streak.charged(sim.criticals);
        f.paysCritical = breath.covers(sim.criticals.cost());
        // Row 13 is a request of its own, that waits for the hit: awaitCritical.
        StrikeChoice.Strike strike = StrikeChoice.choose(f);
        return strike.row() == 13 ? Move.CHAIN : strike.move();
    }

    /** A click now would be a direct critical, if there is stamina for it. */
    private boolean open() { return sim.now < openUntil; }

    @Override
    boolean criticalReady() { return opened(); }

    private boolean opened() { return open() || sim.mind.stance() == Stance.BROKEN && !brokenSpent; }

    /** The feet still hold the hands back. */
    private Set<ComboFlag> busyFeet() {
        boolean waits = rolling() && sim.now < rollAt + CutMatrix.of(Doing.ROLL, Action.STRIKE).ticks()
                || dashing() && sim.now < dashedAt() + CutMatrix.of(dash(), Action.STRIKE).ticks();
        return waits ? EnumSet.of(ComboFlag.DASHING) : NONE;
    }

    @Override
    Set<ComboFlag> heldBack() {
        boolean waits = rolling() && sim.now < rollAt + CutMatrix.of(Doing.ROLL, Action.GUARD).ticks()
                || dashing() && sim.now < dashedAt() + CutMatrix.STANCE_IN_DASH;
        return waits ? EnumSet.of(ComboFlag.DASHING) : NONE;
    }

    private void started(ComboEvent e) {
        sim.tally.strikes++;
        sim.tally.actions++;
        sim.tally.timed += combo.timed() ? 1 : 0;
        body.endIFrames(sim.now);
        held = false;
        deflected = false;
        double ahead = sim.moveX * (sim.fx - sim.x) + sim.moveZ * (sim.fz - sim.z);
        if (e.move() == Move.DASH) {
            dashStrike.close();
            if (ahead > 0) lunge();
        } else if (e.move() == Move.ROLL) {
            rollStrike.close();
        } else if (e.critical()) {
            sim.tally.criticals++;
            boolean direct = opened();
            openUntil = -100;
            brokenSpent |= sim.mind.stance() == Stance.BROKEN;
            streak.lose();
            breath.spend(sim.criticals.cost(), sim.stamina);
            if (direct) lunge();
        }
    }

    /** The strike carries the player to the rival. */
    private void lunge() {
        run.reset();
        push.start(Dir.ZERO, combo.spec().push());
        chases = true;
    }

    private void strike(ComboEvent e) {
        MoveSpec spec = combo.spec();
        if (combo.connected() || sim.distance() > spec.reach() + BlowShape.PLAYER_HALF_WIDTH || !sim.faces(spec.arc())) return;
        combo.strikes(FOE);
        boolean standing = sim.mind.stance() != Stance.BROKEN;
        Answer answer = sim.rival.answer(sim.mind, new Rival.Strike(e.move(), spec, sim.weapon.kind(),
                Math.max(0, e.hit()), sim.front(), (int) (sim.now - combo.hitStart()), combo.timed(), combo.repeated()),
                sim.now);
        sim.apply(answer);
        if (answer.result() != BlowResult.LANDS) {
            sim.tally.blocked++;
            push.reset();
            blades.turnedBack();
            boolean parried = answer.result() == BlowResult.PARRIED;
            combo.interrupt(sim.now, CutMatrix.of(parried ? Doing.DEFLECTED : Doing.BOUNCED, Action.STRIKE).ticks());
            if (parried) {
                sim.tally.parriedBack++;
                deflected = true;
                guard.breakFor(sim.now, (int) (comesOutDeflected() - sim.now));
            }
            return;
        }
        if (answer.dodges()) return;
        sim.tally.landed++;
        sim.hurtFoe(sim.weapon.damage() * spec.damage());
        sim.pushFoe(spec.knockback());
        if (!e.critical()) streak.connect(sim.now, sim.criticals);
        if (standing && sim.mind.stance() == Stance.BROKEN) combo.postureBroke();
    }

    private long comesOutDeflected() {
        return combo.hitStart() + CutMatrix.of(Doing.DEFLECTED, Action.GUARD).from(combo.spec(), false);
    }

    /** Where the body goes on this tick. */
    private void carry() {
        double d = Math.max(1e-6, sim.distance());
        double ux = (sim.fx - sim.x) / d;
        double uz = (sim.fz - sim.z) / d;
        if (run.active() || push.active()) sim.shoved.stop(); // Its speed takes the place of any other.
        if (run.step() == DashStep.PUSH) {
            boolean goesForIt = run.dir().x() * ux + run.dir().z() * uz > 0.5 && combo.buffered();
            double speed = goesForIt ? Push.upTo(mobility.dashSpeed(), d) : mobility.dashSpeed();
            sim.move(run.dir().x() * speed, run.dir().z() * speed, true);
        } else if (push.step() == DashStep.PUSH) {
            double speed = chases ? Push.upTo(push.speed(), d) : push.speed();
            sim.move((chases ? ux : push.dir().x()) * speed, (chases ? uz : push.dir().z()) * speed, false);
        } else if (!blades.carries()) {
            sim.walkOn(sim.moveX, sim.moveZ);
        }
    }

    // What reaches the player.

    @Override
    boolean parries(Blow blow) {
        Parry how = guard.judge(sim.now, 0, sim.guards);
        if (how == Parry.NONE) return false;
        boolean just = how == Parry.PERFECT;
        sim.tally.answer(just ? Tally.Answered.PERFECT_PARRY : Tally.Answered.PARRY);
        guard.markParried();
        blades.defended();
        combo.parried(sim.now);
        streak.charge(sim.now, sim.criticals);
        breath.restore(just ? pays.perfectStamina() : pays.parryStamina(), sim.stamina);
        opens(sim.guards.staggerTicks());
        sim.stagger(sim.rival.parried(sim.mind, just ? pays.perfectPosture() : pays.parryPosture(), sim.now));
        return true;
    }

    private void opens(int ticks) {
        openUntil = sim.now + ticks;
        sim.stagger(ticks);
    }

    @Override
    void shattered() {
        deflected = false;
        brokenAt = sim.now;
    }

    @Override
    void dodged(Blow blow, long ago) {
        if (ago > mobility.dashIFrameTicks() || !wouldHaveHit(blow)) return;
        boolean just = PerfectStep.dodged(body.lastDashStart(), sim.now, blow.shape(),
                sim.spot(dashFromX, dashFromZ, PlayerSim.TALL), PlayerSim.RIVAL_TALL);
        sim.tally.answer(just ? Tally.Answered.PERFECT_STEP : Tally.Answered.DASH);
        blades.defended();
        if (!just) return;
        perfect = pays.stepRests();
        breath.restore(pays.stepStamina(), sim.stamina);
        if (blow.power() != BlowPower.UNSTOPPABLE) {
            streak.connect(sim.now, sim.criticals);
            return;
        }
        streak.charge(sim.now, sim.criticals);
        opens(headOn && blow.shape().kind() == BlowShape.Kind.LINE ? pays.stepIntoThrust() : pays.stepOpens());
        sim.stagger(sim.rival.worn(sim.mind, pays.stepPosture(), sim.now));
    }
}
