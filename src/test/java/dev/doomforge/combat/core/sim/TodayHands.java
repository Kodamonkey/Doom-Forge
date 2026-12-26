package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.DefenseRule;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;

/** The rules of today, step by step as {@code Duel} plays them. */
final class TodayHands extends Hands {
    /** {@code ClientCombat} still takes a held button for the critical this long after a hit. */
    private static final int CRITICAL_GRACE = 5;

    private long dashStart = -100;
    private long safeUntil = -100;
    private long lastEnd = -100;
    private double dashX;
    private double dashZ;

    TodayHands(PlayerSim sim) { super(sim); }

    @Override
    void attack(boolean held) {
        if (!blades.press(true, dashing())) return;
        boolean deserved = held && streak.charged(sim.criticals) && breath.covers(sim.criticals.cost());
        boolean after = sim.rules.bareCritical() || combo.active() || sim.now - lastEnd <= CRITICAL_GRACE;
        if (deserved && after) {
            if (combo.active() && combo.hitIndex() == ComboState.CRITICAL) return;
            combo.requestCritical(sim.criticals.hit(), ++seq);
            if (combo.active()) return;
        }
        if (guard.stance() || combo.active() && combo.buffered()) return;
        sim.tally.asked++;
        combo.press(sim.now, ++seq, NONE, sim.combos, true);
    }

    @Override
    boolean dash(double ux, double uz) {
        sim.tally.asked++;
        if (dashIn() > 0) {
            sim.tally.unanswered++;
            return false;
        }
        if (!sim.rules.freeDash() && !breath.spend(dashCost(), sim.stamina)) {
            sim.tally.tired++;
            return false;
        }
        if (!blades.canCut()) {
            sim.tally.unanswered++;
            return false;
        }
        blades.cut();
        sim.tally.actions++;
        dashX = ux * mobility.dashSpeed();
        dashZ = uz * mobility.dashSpeed();
        dashStart = sim.now;
        dashFromX = sim.x;
        dashFromZ = sim.z;
        safeUntil = sim.now + mobility.dashIFrameTicks();
        combo.cancel();
        return true;
    }

    /** Nobody rolls today. */
    @Override
    boolean roll(double ux, double uz) { return false; }

    @Override
    void raiseGuard() {
        if (guard.held() || !blades.canCut()) return;
        sim.tally.asked++;
        sim.tally.actions++;
        blades.cut();
        if (combo.active()) combo.loseWeapon();
        guard.press(sim.now, sim.guards, true);
    }

    private boolean dashing() { return sim.now - dashStart < mobility.dashTicks(); }

    @Override
    void formBegan(boolean carries) { safeUntil = Math.min(safeUntil, sim.now); }

    @Override
    int dashIn() { return (int) Math.max(0, mobility.groundDashCooldownTicks() - (sim.now - dashStart)); }

    @Override
    boolean protectedNow() { return sim.now <= safeUntil; }

    @Override
    void tick() {
        blades.press(false, dashing());
        if (!sim.rules.bodies()) fight();
        if (dashing()) {
            sim.shoved.stop();
            sim.move(dashX, dashZ, true);
        } else if (!blades.carries()) {
            double speed = combo.active() && sim.rules.slowed() ? 0.6 : 1;
            sim.walkOn(sim.moveX * speed, sim.moveZ * speed);
        }
    }

    @Override
    void strikes() {
        if (sim.rules.bodies()) fight();
    }

    private void fight() {
        blades.tick();
        for (ComboEvent e : combo.tick(sim.now, NONE, sim.combos, true)) {
            if (e.type() == ComboEvent.Type.STARTED) {
                sim.tally.strikes++;
                sim.tally.actions++;
                safeUntil = Math.min(safeUntil, sim.now);
                if (e.critical()) {
                    sim.tally.criticals++;
                    streak.lose();
                    breath.spend(sim.criticals.cost(), sim.stamina);
                }
            } else if (e.type() == ComboEvent.Type.ENDED) {
                lastEnd = sim.now;
            } else if (e.type() == ComboEvent.Type.IMPACT) {
                blades.follows(e.hit(), combo.hit());
                strike(e.hit());
            } else if (e.type() == ComboEvent.Type.CANCELLED) {
                blades.cancelEcho();
            }
        }
        blades.echo();
        guard.update(sim.now, NONE, striking(), sim.guards);
        streak.tick(sim.now, sim.criticals);
        breath.tick(!guard.stance(), sim.stamina);
    }

    private void strike(int index) {
        if (sim.distance() > PlayerSim.REACH + sim.combos.reachBonus() + BlowShape.PLAYER_HALF_WIDTH
                || !sim.faces(sim.combos.arcDegrees())) return;
        boolean critical = index == ComboState.CRITICAL;
        Answer answer = sim.mind.answer(new Hit(critical ? BlowKind.CRITICAL : BlowKind.COMBO, sim.weapon.kind(),
                Math.max(0, index), sim.front(), (int) (sim.now - combo.hitStart())), sim.now);
        sim.apply(answer);
        if (answer.result() != BlowResult.LANDS) {
            sim.tally.blocked++;
            boolean parried = answer.result() == BlowResult.PARRIED;
            sim.tally.parriedBack += parried ? 1 : 0;
            blades.cancelEcho();
            combo.interrupt(sim.now, parried ? sim.guards.cutTicks() : sim.guards.bounceTicks());
            if (parried) guard.breakFor(sim.now, sim.guards.cutTicks());
            return;
        }
        if (answer.dodges()) return;
        sim.tally.landed++;
        sim.hurtFoe(sim.weapon.damage() * (critical ? sim.criticals.hit() : sim.combos.hit(index)).damageFraction());
        sim.pushFoe((critical ? sim.criticals.hit() : sim.combos.hit(index)).knockback());
        if (!critical) streak.connect(sim.now, sim.criticals);
    }

    @Override
    Defense first(boolean dash, boolean parry, boolean guard) { return DefenseRule.first(false, false, dash, parry, guard); }

    @Override
    boolean parries() { return guard.parries(sim.now, sim.guards.parryTicks()); }

    @Override
    void parried() {
        sim.tally.answer(Tally.Answered.PARRY);
        guard.markParried();
        blades.defended();
        streak.charge(sim.now, sim.criticals);
        sim.stagger(sim.guards.staggerTicks());
        sim.stagger(sim.mind.parried(sim.now));
    }

    @Override
    boolean criticalReady() { return streak.charged(sim.criticals); }

    @Override
    long dashedAt() { return dashStart; }

    @Override
    void dodged(Blow blow, long ago) {
        if (ago > mobility.dashIFrameTicks() || !wouldHaveHit(blow)) return;
        sim.tally.answer(Tally.Answered.DASH);
    }
}
