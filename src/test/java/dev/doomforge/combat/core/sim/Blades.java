package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormChoice;
import dev.doomforge.combat.core.twinblades.FormRun;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.combat.core.twinblades.SecondEdge;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;
import java.util.Optional;

/** The twin blades branch in the hands of a simulated player, as {@code ClientForms} and {@code ServerForms} play it. */
final class Blades {
    /** {@code WindCut.SPEED}. */
    private static final double WIND_SPEED = 1.25;
    /** {@code CombatData.FORM_DEBT_TICKS}. */
    private static final int DEBT = 10;
    /** Between the middles of both when the counter ends: {@code CounterStep}. */
    private static final double BEYOND = 1.1;
    /** {@code ClientForms.KEPT_TICKS}. */
    private static final int KEPT = 6;
    private static final long NEVER = Long.MAX_VALUE;

    private final PlayerSim sim;
    private final Hands hands;
    private final FormRun run = new FormRun();
    private final SecondEdge second = new SecondEdge();
    private long defendedAt = -1000;
    private long keptAt = -1000;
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

    /** The server begins the crossing a tick behind the client, and until its cut nothing touches the player. */
    boolean untouchable() { return run.untouchable(sim.now - 1); }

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

    /**
     * As {@code ClientForms.press}.
     *
     * @param pressed there is a new click on this tick
     * @return whether there is a click for the chain
     */
    boolean press(boolean pressed, boolean feetBusy) {
        if (run.active() && run.left(sim.now) == 0) run.stop(); // The next strike may come on its last tick.
        if (run.active()) {
            if (pressed) keptAt = sim.now;
            return false;
        }
        if (!pressed && sim.now - keptAt > KEPT) return false;
        boolean free = hands.guard.held() && !hands.combo.active() && !hands.combo.buffered() && !hands.guard.broken(sim.now);
        Optional<Form> form = free ? FormChoice.choose(facts()) : Optional.empty();
        if (form.isEmpty()) {
            keptAt = -1000;
            return true;
        }
        if (hands.combo.owes(sim.now) || feetBusy) {
            if (pressed) keptAt = sim.now;
            return false;
        }
        keptAt = -1000;
        sim.tally.asked++;
        if (FormChoice.pays(form.get(), facts())) start(form.get()); else sim.tally.tired++;
        return false;
    }

    private void start(Form form) {
        FormSpec spec = FormSpec.of(form);
        hands.breath.spend(spec.stamina(), sim.stamina);
        if (spec.spendsStreak()) hands.streak.lose();
        if (form == Form.COUNTER_EDGE) defendedAt = -1000;
        run.start(sim.now, form, 0);
        connected = false;
        double d = Math.max(1e-6, sim.distance());
        aheadX = (sim.fx - sim.x) / d;
        aheadZ = (sim.fz - sim.z) / d;
        hands.formBegan(spec.crossing() > 0 || spec.follow() > 0);
        sim.tally.strikes++;
        sim.tally.actions++;
        sim.tally.forms.merge(form, 1, Integer::sum);
    }

    /** A dash, a roll or the guard takes its place. */
    void cut() {
        if (!run.active()) return;
        int debt = Math.min(run.left(sim.now), DEBT);
        run.stop();
        hands.combo.interrupt(sim.now, debt);
    }

    private void thrownBack(int ticks) {
        int debt = Math.min(run.left(sim.now), DEBT);
        run.stop();
        second.cancel();
        hands.combo.interrupt(sim.now, debt + ticks);
    }

    private void parriedBack() {
        thrownBack(sim.guards.cutTicks());
        hands.guard.breakFor(sim.now, sim.guards.cutTicks());
    }

    /** A hit of the chain has made its contact. */
    void follows(int hit, HitSpec spec) {
        if (sim.weapon.doubled()) second.follow(sim.now, hit, spec, sim.now - spec.impactTick());
    }

    void cancelEcho() { second.cancel(); }

    void echo() {
        for (SecondEdge.Echo echo : second.due(sim.now)) {
            if (!reaches(PlayerSim.REACH + sim.combos.reachBonus(), sim.combos.arcDegrees())) continue;
            Answer answer = hands.struck(new Hit(BlowKind.SECOND_EDGE, sim.weapon.kind(), echo.hit(), sim.front(),
                    (int) (sim.now - hands.combo.hitStart())));
            if (answer.result() == BlowResult.PARRIED) {
                sim.tally.parriedBack++;
                parriedBack();
                return;
            }
            if (answer.result() == BlowResult.LANDS && !answer.dodges()) sim.hurtFoe(sim.weapon.damage() * echo.spec().damageFraction());
        }
    }

    void tick() {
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
        Answer answer = hands.struck(new Hit(kind, sim.weapon.kind(), index, sim.front(), (int) (sim.now - run.startedAt()),
                Toll.of(c.posture())));
        if (answer.result() != BlowResult.LANDS) {
            sim.tally.blocked++;
            boolean parried = answer.result() == BlowResult.PARRIED;
            if (kind != BlowKind.FORM || !parried && !run.bounces()) return;
            sim.tally.parriedBack += parried ? 1 : 0;
            if (parried) parriedBack(); else thrownBack(sim.guards.bounceTicks());
            return;
        }
        if (answer.dodges()) return;
        sim.tally.landed++;
        sim.hurtFoe(sim.weapon.damage() * c.damage());
        sim.pushFoe(c.knockback());
        if ((streak || kind == BlowKind.ARCANE_CUT) && !connected) hands.streak.connect(sim.now, sim.criticals);
        connected = true;
    }

    /** True if the form moves the feet on this tick: from the one after the click. */
    boolean carries() {
        if (!run.active() || run.startedAt() == sim.now) return false;
        FormSpec spec = FormSpec.of(run.form());
        int left = (int) (spec.crossing() - (sim.now - run.startedAt()) + 1);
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
