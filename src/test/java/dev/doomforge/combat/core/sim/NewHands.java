package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.Advance;
import dev.doomforge.combat.core.Click;
import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.DefenseAward;
import dev.doomforge.combat.core.DefenseRule;
import dev.doomforge.combat.core.Footwork;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.mobility.core.DashRun;
import dev.doomforge.mobility.core.DashStep;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Flag;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityRules;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.PerfectStep;
import dev.doomforge.mobility.core.PressBuffer;
import dev.doomforge.mobility.core.Push;
import dev.doomforge.mobility.core.RejectReason;
import dev.doomforge.mobility.core.Roll;
import dev.doomforge.mobility.core.Side;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The rules of the new core, through the same classes that the game asks. The server is taken to agree at once with what
 * the client shows.
 */
final class NewHands extends Hands {
    /** The rival is one, and its id in the hits is this. */
    private static final int FOE = 1;
    /** {@code ClientMobility}, {@code ClientRoll} and {@code ClientCombat}: how long each press is worth something. */
    private static final int DASH_KEPT = 6;
    private static final int ROLL_KEPT = 7;
    private static final int CRITICAL_GRACE = 5;
    private static final long NOTHING = Long.MIN_VALUE;
    /** {@code ClientLunge}: a dash with a click waiting goes for whoever is this near its way. */
    private static final double AIM_COS = Math.cos(Math.toRadians(30));

    private final MoveTable table;
    private final Footwork feet = new Footwork();
    private final MobilityState body = new MobilityState();
    private final PressBuffer dashPress = new PressBuffer(DASH_KEPT);
    private final PressBuffer rollPress = new PressBuffer(ROLL_KEPT);
    private final DashRun run = new DashRun();
    private final Push roll = new Push();
    private final Push lunge = new Push();

    private boolean dashAsked;
    private boolean rollAsked;
    private Dir dashTo = Dir.ZERO;
    private Dir rollTo = Dir.ZERO;
    private Dir dashDir = Dir.ZERO;
    private boolean guardAsked;
    private boolean guardDown;
    private boolean clicked;
    /** The attack button stays down since the last click. */
    private boolean held;
    private long lastEnd = -100;
    /** Something was asked for on this tick, in place of whatever waited. */
    private boolean replaced;
    /** This loss of balance of the rival's leaves it open to a critical. */
    private boolean opened;
    /** The last parry, if its strike is still to come. */
    private long parriedAt = NOTHING;
    /** What the strike of the chain in progress still steps forward. */
    private List<Double> steps = List.of();

    NewHands(PlayerSim sim) {
        super(sim);
        table = MoveTable.of(sim.weapon.kind(), sim.combos, sim.criticals.hit());
    }

    // The keys.

    @Override
    void attack(boolean held) {
        clicked = true;
        this.held = held;
    }

    @Override
    boolean dash(double ux, double uz) {
        if (!asks(MobilityMove.DASH)) return false;
        dashAsked = true;
        dashTo = new Dir(ux, uz);
        return true;
    }

    @Override
    boolean roll(double ux, double uz) {
        if (!asks(MobilityMove.ROLL)) return false;
        rollAsked = true;
        rollTo = new Dir(ux, uz);
        return true;
    }

    private boolean asks(MobilityMove move) {
        sim.tally.asked++;
        if (breath.covers(mobility.cost(move))) return true;
        sim.tally.tired++;
        return false;
    }

    @Override
    void raiseGuard() {
        if (guardHeld()) return;
        sim.tally.asked++;
        sim.tally.actions++;
        guardAsked = true;
        guardDown = true;
    }

    @Override
    boolean guardHeld() { return guardAsked || guardDown; }

    @Override
    void lowerGuard() {
        guardDown = false;
        guard.hold(false);
    }

    @Override
    long dashedAt() { return Math.max(-100, body.lastDashStart()); }

    @Override
    int dashIn() {
        return !body.groundDashTooSoon(sim.now, mobility, 0) ? 0
                : (int) (mobility.groundDashCooldownTicks() - (sim.now - dashedAt()));
    }

    @Override
    boolean protectedNow() { return body.invulnerableAt(sim.now); }

    @Override
    double height() { return feet.low(sim.now) ? Roll.LOW_HEIGHT : PlayerSim.TALL; }

    // A tick.

    @Override
    void tick() {
        body.tickGround(!sim.shoved.aloft());
        moveFeet();
        carry();
        replaced = raise() || clicked;
        feet.keepPlace(sim.now, combo);
        wantCritical(choose());
    }

    @Override
    void strikes() {
        blades.tick();
        List<ComboEvent> events = combo.tick(sim.now, waits(feet.holds(Action.STRIKE, sim.now)), sim.combos, false);
        boolean critical = events.stream().anyMatch(e -> e.type() == ComboEvent.Type.STARTED && e.critical());
        for (ComboEvent e : events) {
            switch (e.type()) {
                case STARTED -> started(e);
                case IMPACT, ACTIVE -> {
                    if (e.type() == ComboEvent.Type.IMPACT && e.move() == Move.CHAIN) blades.follows(e.hit(), combo.hit());
                    strike(e);
                }
                case CANCELLED -> {
                    steps = List.of();
                    lunge.stop();
                    blades.cancelEcho();
                }
                case DROPPED -> sim.tally.unanswered += replaced || critical || e.critical() ? 0 : 1;
                case ENDED -> lastEnd = sim.now;
            }
        }
        blades.echo();
        guard.opensKept(sim.now, sim.guards, false);
        guard.update(sim.now, heldBack(), striking(), sim.guards);
        streak.tick(sim.now, sim.criticals);
        breath.tick(!guard.stance(), sim.stamina);
    }

    private static Set<ComboFlag> waits(boolean feetHold) { return feetHold ? EnumSet.of(ComboFlag.DASHING) : NONE; }

    @Override
    Set<ComboFlag> heldBack() { return waits(feet.holdsStance(sim.now)); }

    private void moveFeet() {
        if (rollAsked) dashPress.clear();
        if (dashAsked) rollPress.clear();
        keep(rollPress, rollAsked);
        keep(dashPress, dashAsked);
        rollAsked = false;
        dashAsked = false;
        if (rollPress.waiting() && guard.loses(Action.ROLL, sim.now)) {
            rollPress.clear();
            sim.tally.unanswered++;
        }
        if (rollPress.waiting() && blades.canCut() && !guard.broken(sim.now) && feet.lets(Action.ROLL, sim.now, combo)
                && moves(MobilityMove.ROLL, rollTo).accepted()) {
            rollPress.clear();
            roll.start(rollTo, Push.ROLL);
        }
        if (dashPress.waiting() && blades.canCut()) {
            Decision decision = moves(MobilityMove.DASH, dashTo);
            if (decision.accepted()) {
                dashFromX = sim.x;
                dashFromZ = sim.z;
                dashDir = dashTo;
                run.start(dashTo, mobility.dashTicks());
            }
            if (decision.reason() != RejectReason.TOO_SOON) {
                dashPress.clear();
                sim.tally.unanswered += decision.accepted() ? 0 : 1;
            }
        }
    }

    private void keep(PressBuffer press, boolean pressed) {
        boolean waited = press.waiting();
        press.tick(pressed);
        if (waited && !press.waiting()) sim.tally.unanswered++;
    }

    private Decision moves(MobilityMove move, Dir to) {
        // Whoever meets a knight can dash in the air already: a blow lifts them, and that is when they need it.
        MobilityFacts facts = new MobilityFacts(sim.shoved.aloft() ? EnumSet.noneOf(Flag.class) : EnumSet.of(Flag.GROUNDED),
                breath.amount(), sim.now, EnumSet.of(Ability.AIR_DASH), null);
        Decision decision = MobilityRules.decide(move, body, facts, mobility, Side.CLIENT);
        if (!decision.accepted()) return decision;
        sim.tally.actions++;
        blades.cut();
        breath.spend(decision.staminaCost(), sim.stamina);
        feet.moves(move, sim.now, mobility.dashTicks(), 0, combo);
        run.reset();
        roll.reset();
        lunge.reset();
        body.record(move, facts, mobility);
        return decision;
    }

    /** True if the guard has just cut what the player was doing. */
    private boolean raise() {
        boolean pressed = guardAsked && !feet.holds(Action.GUARD, sim.now) && blades.canCut();
        if (pressed) {
            guardAsked = false;
            held = false;
            blades.cut();
            combo.cutByGuard(sim.now);
            guard.pressPerfect(sim.now, sim.guards, false);
            body.endIFrames(sim.now);
        }
        guard.hold(guardDown);
        return pressed;
    }

    @Override
    void formBegan(boolean carries) {
        body.endIFrames(sim.now);
        held = false;
        if (!carries) return;
        run.reset();
        roll.reset();
        lunge.reset();
    }

    /** True for a critical on somebody open. */
    private boolean choose() {
        clicked = blades.press(clicked, feet.holds(Action.STRIKE, sim.now));
        boolean open = open() && sim.faces(StrikeChoice.OPEN_CONE) && sim.distance() - sim.foe.half()
                <= PlayerSim.REACH + sim.combos.reachBonus() + StrikeChoice.OPEN_STEP;
        StrikeChoice.Facts facts = feet.facts(table, open, breath.covers(sim.criticals.cost()), sim.now);
        if (parriedAt != NOTHING && !open()) facts.sinceParry = (int) (sim.now - parriedAt);
        Click click = Click.of(facts);
        boolean asks = click.critical() && (clicked || combo.buffered());
        if (clicked) {
            if (!combo.buffered()) sim.tally.asked++;
            click.press(combo, sim.now, ++seq, waits(feet.holds(Action.STRIKE, sim.now)), table, sim.combos);
        } else {
            combo.choose(click.strike().move());
        }
        clicked = false;
        return asks;
    }

    /** @param asks somebody is open */
    private void wantCritical(boolean asks) {
        boolean wanted = held && (combo.active() ? combo.move() != Move.CRITICAL : sim.now - lastEnd <= CRITICAL_GRACE)
                && streak.charged(sim.criticals) && breath.covers(sim.criticals.cost());
        combo.awaitCritical(asks || wanted ? table.spec(Move.CRITICAL, 0) : null, seq + 1, asks);
    }

    private boolean open() { return opened && sim.staggered(); }

    @Override
    boolean criticalReady() { return open(); }

    private void started(ComboEvent e) {
        seq = Math.max(seq, e.seq());
        sim.tally.strikes++;
        sim.tally.actions++;
        sim.tally.timed += combo.timed() ? 1 : 0;
        body.endIFrames(sim.now);
        feet.struck(e.move(), sim.now);
        held = false;
        steps = e.move() == Move.CHAIN || e.move() == Move.ANSWER ? combo.spec().push() : List.of();
        double far = combo.spec().reach() + steps.stream().mapToDouble(s -> s).sum();
        if (sim.distance() - sim.foe.half() >= far || !sim.faces(Advance.AIM)) steps = List.of();
        if (e.move() == Move.ANSWER || e.critical() && open()) parriedAt = NOTHING;
        if (e.critical()) {
            sim.tally.criticals++;
            streak.lose();
            breath.spend(sim.criticals.cost(), sim.stamina);
            if (open()) lunge(combo.spec().push());
        } else if (e.move() == Move.DASH && sim.moveX * (sim.fx - sim.x) + sim.moveZ * (sim.fz - sim.z) > 0) {
            List<Double> push = combo.spec().push(); // The dash has already moved the player on this tick.
            lunge(run.active() && !push.isEmpty() ? push.subList(1, push.size()) : push);
        }
    }

    /** The strike carries the player to the rival, in place of whatever else did. */
    private void lunge(List<Double> push) {
        if (push.isEmpty()) return;
        run.reset();
        roll.reset();
        double d = Math.max(1e-6, sim.distance());
        lunge.start(new Dir((sim.fx - sim.x) / d, (sim.fz - sim.z) / d), push);
    }

    private void strike(ComboEvent e) {
        MoveSpec spec = combo.spec();
        if (combo.connected() || sim.distance() > spec.reach() + sim.foe.half() || !sim.faces(spec.arc())) return;
        combo.strikes(FOE);
        if (e.critical()) opened = false; // Before it answers: losing its posture to this one opens it again.
        boolean stood = !sim.foe.broken();
        long reeled = sim.staggeredUntil;
        BlowKind kind = BlowKind.of(e.move());
        Answer answer = sim.foe.answer(sim.hit(kind, Math.max(0, e.hit()), (int) (sim.now - combo.hitStart()), Toll.of(combo)));
        opened = opened && sim.staggeredUntil == reeled || stood && sim.foe.broken();
        if (answer.result() != BlowResult.LANDS) {
            sim.tally.blocked++;
            boolean parried = answer.result() == BlowResult.PARRIED;
            sim.tally.parriedBack += parried ? 1 : 0;
            int ticks = parried ? sim.guards.cutTicks() : sim.guards.bounceTicks();
            blades.cancelEcho();
            combo.interrupt(sim.now, ticks);
            if (parried) guard.breakFor(sim.now, ticks);
            return;
        }
        if (answer.dodges()) return;
        sim.tally.landed++;
        sim.foe.hurt(sim.weapon.damage() * spec.damage(), kind);
        sim.foe.push(spec.knockback());
        if (!e.critical()) streak.connect(sim.now, sim.criticals);
    }

    @Override
    Answer struck(Hit hit) {
        boolean stood = !sim.foe.broken();
        long reeled = sim.staggeredUntil;
        Answer answer = super.struck(hit);
        opened = opened && sim.staggeredUntil == reeled || stood && sim.foe.broken();
        return answer;
    }

    /** Where the body goes on this tick. */
    private void carry() {
        double d = Math.max(1e-6, sim.distance());
        double gap = Math.max(0, d - sim.foe.half());
        if (run.active() || roll.active() || lunge.active()) sim.shoved.stop(); // Its speed takes the place of any other.
        boolean dashes = run.step() == DashStep.PUSH;
        boolean rolls = roll.step() == DashStep.PUSH;
        boolean lunges = lunge.step() == DashStep.PUSH;
        if (dashes) {
            boolean goesForIt = (run.dir().x() * (sim.fx - sim.x) + run.dir().z() * (sim.fz - sim.z)) / d >= AIM_COS
                    && (combo.buffered() || combo.active() && combo.move() == Move.DASH);
            push(run.dir(), goesForIt ? Push.upTo(mobility.dashSpeed(), gap) : mobility.dashSpeed(), true);
        } else if (rolls) {
            push(roll.dir(), roll.speed(), false);
        } else if (lunges) {
            push(lunge.dir(), Push.upTo(lunge.speed(), gap), false);
        } else if (!blades.carries()) {
            sim.walkOn(sim.moveX, sim.moveZ);
            step();
        }
        if (!steps.isEmpty()) steps = steps.subList(1, steps.size());
    }

    /** Whoever walks towards the rival gets there sooner. Whoever runs is quick enough. */
    private void step() {
        double d = Math.max(1e-6, sim.distance());
        if (steps.isEmpty() || Math.hypot(sim.moveX, sim.moveZ) > PlayerSim.WALK * sim.rules.pace() + 1e-6 || sim.shoved.aloft() || !sim.faces(Advance.AIM)
                || sim.moveX * (sim.fx - sim.x) + sim.moveZ * (sim.fz - sim.z) <= 0) return;
        push(new Dir((sim.fx - sim.x) / d, (sim.fz - sim.z) / d), Push.upTo(steps.getFirst(), Math.max(0, d - sim.foe.half())), false);
    }

    private void push(Dir to, double speed, boolean through) { sim.move(to.x() * speed, to.z() * speed, through); }

    // What reaches the player.

    @Override
    Defense first(boolean dash, boolean parry, boolean guard) { return DefenseRule.withNewCore(false, false, parry, dash, guard); }

    @Override
    boolean parries() { return guard.judge(sim.now, 0, sim.guards) != Parry.NONE; }

    @Override
    void parried(Blow blow) {
        Parry how = guard.judge(sim.now, 0, sim.guards);
        sim.tally.answer(how == Parry.PERFECT ? Tally.Answered.PERFECT_PARRY : Tally.Answered.PARRY);
        guard.markParried(how);
        blades.defended();
        combo.parried(sim.now);
        sim.foe.parried(blow, how);
        give(DefenseAward.of(how));
        opened = sim.staggered();
        parriedAt = sim.now;
    }

    private void give(DefenseAward award) {
        if (award.fullStreak()) streak.charge(sim.now, sim.criticals); else streak.connect(sim.now, sim.criticals);
        breath.restore(award.stamina(), sim.stamina);
    }

    @Override
    void dodged(Blow blow, long ago) {
        if (ago > mobility.dashIFrameTicks() || !wouldHaveHit(blow)) return;
        boolean just = PerfectStep.dodged(body.lastDashStart(), sim.now, blow.shape(),
                sim.spot(dashFromX, dashFromZ, 0, PlayerSim.TALL), sim.foe.tall());
        sim.tally.answer(just ? Tally.Answered.PERFECT_STEP : Tally.Answered.DASH);
        if (!just) return;
        blades.defended();
        boolean headOn = blow.shape().kind() == BlowShape.Kind.LINE
                && PerfectStep.towards(dashDir, sim.fx - dashFromX, sim.fz - dashFromZ);
        DefenseAward award = DefenseAward.step(blow.power(), headOn, dashCost());
        give(award);
        body.steppedPerfectly();
        feet.steppedPerfectly();
        if (award.opens() == 0) return;
        sim.foe.stepped(award);
        opened = sim.staggered();
    }
}
