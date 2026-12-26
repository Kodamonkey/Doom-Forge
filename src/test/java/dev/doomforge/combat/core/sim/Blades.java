package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.wawi.Form;
import dev.doomforge.combat.core.wawi.FormChoice;
import dev.doomforge.combat.core.wawi.FormRun;
import dev.doomforge.combat.core.wawi.FormSpec;
import dev.doomforge.combat.core.wawi.SecondEdge;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;
import java.util.Optional;

/** The wawi branch in the hands of a simulated player, as {@code ClientForms} and {@code ServerForms} play it. */
final class Blades {
    /** {@code WindCut.SPEED}. */
    private static final double WIND_SPEED = 1.25;
    /** {@code CombatData.FORM_DEBT_TICKS}. */
    private static final int DEBT = 10;
    /** Between the middles of both when the counter ends: {@code CounterStep}. */
    private static final double BEYOND = 1.1;
    private static final long NEVER = Long.MAX_VALUE;

    private final PlayerSim sim;
    private final Hands hands;
    private final FormRun run = new FormRun();
    private final SecondEdge second = new SecondEdge();
    private long defendedAt = -1000;
    private long windLands = NEVER;
    private boolean connected;
    private double aheadX;
    private double aheadZ;

    Blades(PlayerSim sim, Hands hands) {
        this.sim = sim;
        this.hands = hands;
    }

    boolean active() { return run.active(); }

    boolean canCut() { return !run.active() || run.canCut(sim.now); }

    boolean untouchable() { return run.untouchable(sim.now); }

    long startedAt() { return run.startedAt(); }

    int lands() { return FormSpec.of(run.form()).contacts().getFirst().tick(); }

    /** A parry or a dodge a moment ago. */
    boolean answers() { return sim.now - defendedAt <= 20 && next().filter(f -> f == Form.COUNTER_EDGE || f == Form.EDGE_STORM).isPresent(); }

    void defended() { defendedAt = sim.now; }

    /** What a click behind the guard would give now. */
    Optional<Form> next() { return FormChoice.choose(facts()).filter(form -> FormChoice.pays(form, facts())); }

    private FormChoice.Facts facts() {
        FormChoice.Facts f = new FormChoice.Facts();
        f.light = true;
        f.covered = true;
        f.known = sim.weapon.forms();
        f.streakFull = hands.streak.charged(sim.criticals);
        f.foeAt = sim.faces(90) ? sim.distance() - BlowShape.PLAYER_HALF_WIDTH : Double.POSITIVE_INFINITY;
        f.sinceDefence = (int) Math.min(1000, sim.now - defendedAt);
        f.defendedAt = f.foeAt;
        f.stamina = hands.breath.amount();
        return f;
    }

    /** A click. False if it is for the chain. */
    boolean press(boolean feetBusy) {
        if (sim.weapon.forms().isEmpty() || !hands.guard.held() || hands.guard.broken(sim.now)) return false;
        if (run.active() || hands.combo.active() || feetBusy || hands.combo.owes(sim.now)) return true;
        Optional<Form> form = FormChoice.choose(facts());
        if (form.isEmpty()) return false;
        sim.tally.asked++;
        FormSpec spec = FormSpec.of(form.get());
        if (!FormChoice.pays(form.get(), facts())) {
            sim.tally.tired++;
            return true;
        }
        hands.breath.spend(spec.stamina(), sim.stamina);
        if (spec.spendsStreak()) hands.streak.lose();
        run.start(sim.now, form.get(), 0);
        connected = false;
        defendedAt = -1000;
        double d = Math.max(1e-6, sim.distance());
        aheadX = (sim.fx - sim.x) / d;
        aheadZ = (sim.fz - sim.z) / d;
        sim.tally.strikes++;
        sim.tally.actions++;
        return true;
    }

    /** A dash: nothing is owed after it. */
    void cutByFeet() {
        run.stop();
        second.cancel();
    }

    void cutByGuard() {
        if (run.active()) stop(0);
    }

    private void stop(int more) {
        int debt = Math.min(run.left(sim.now), DEBT);
        run.stop();
        second.cancel();
        hands.combo.interrupt(sim.now, debt + more);
    }

    /** A hit of the chain has made its contact. */
    void follows(int hit, HitSpec spec) {
        if (sim.weapon.doubled()) second.follow(sim.now, hit, spec);
    }

    void turnedBack() { second.cancel(); }

    void tick() {
        for (SecondEdge.Echo echo : second.due(sim.now)) {
            if (!reaches(PlayerSim.REACH + sim.combos.reachBonus(), sim.combos.arcDegrees())) continue;
            Answer answer = sim.mind.answer(new Hit(BlowKind.SECOND_EDGE, sim.weapon.kind(), echo.hit(), sim.front(), 0), sim.now);
            sim.apply(answer);
            if (answer.result() == BlowResult.LANDS && !answer.dodges()) sim.hurtFoe(sim.weapon.damage() * echo.spec().damageFraction());
        }
        if (sim.now >= windLands) {
            windLands = NEVER;
            cut(FormSpec.of(Form.WIND_BLADE).contacts().getFirst(), BlowKind.ARCANE_CUT, 0, false);
        }
        if (!run.active()) return;
        FormSpec spec = FormSpec.of(run.form());
        for (FormRun.Step step : run.tick(sim.now)) {
            if (step.ended()) return;
            if (run.form() == Form.WIND_BLADE) {
                if (sim.distance() <= spec.reach()) windLands = sim.now + (long) Math.ceil(sim.distance() / WIND_SPEED);
            } else if (reaches(spec.reach(), spec.arc())) {
                cut(spec.contacts().get(step.contact()), BlowKind.FORM, step.contact(), !spec.spendsStreak());
            }
            if (!run.active()) return;
        }
    }

    private boolean reaches(double reach, double arc) {
        return sim.distance() <= reach + BlowShape.PLAYER_HALF_WIDTH && sim.faces(arc);
    }

    private void cut(FormSpec.Contact c, BlowKind kind, int index, boolean streak) {
        Answer answer = sim.mind.answer(new Hit(kind, sim.weapon.kind(), index, sim.front(), (int) (sim.now - run.startedAt()),
                Toll.of(c.posture())), sim.now);
        sim.apply(answer);
        if (answer.result() != BlowResult.LANDS) {
            sim.tally.blocked++;
            boolean parried = answer.result() == BlowResult.PARRIED;
            if (kind != BlowKind.FORM || !parried && !run.bounces()) return;
            sim.tally.parriedBack += parried ? 1 : 0;
            stop(parried ? sim.guards.cutTicks() : sim.guards.bounceTicks());
            if (parried) hands.guard.breakFor(sim.now, sim.guards.cutTicks());
            return;
        }
        if (answer.dodges()) return;
        sim.tally.landed++;
        sim.hurtFoe(sim.weapon.damage() * c.damage());
        sim.pushFoe(c.knockback());
        if ((streak || kind == BlowKind.ARCANE_CUT) && !connected) hands.streak.connect(sim.now, sim.criticals);
        connected = true;
    }

    /** True if the form moves the feet on this tick. */
    boolean carries() {
        if (!run.active()) return false;
        FormSpec spec = FormSpec.of(run.form());
        int left = (int) (spec.crossing() - (sim.now - run.startedAt()));
        if (left > 0) {
            sim.shoved.stop();
            double toX = sim.fx + aheadX * BEYOND - sim.x;
            double toZ = sim.fz + aheadZ * BEYOND - sim.z;
            sim.move(toX / left, toZ / left, true);
            return true;
        }
        if (spec.follow() == 0 || sim.shoved.moving()) return false;
        double d = Math.max(1e-6, sim.distance());
        double step = spec.advance(d - BlowShape.PLAYER_HALF_WIDTH);
        sim.move((sim.fx - sim.x) / d * step, (sim.fz - sim.z) / d * step, false);
        return true;
    }
}
