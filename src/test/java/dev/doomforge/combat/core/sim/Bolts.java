package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.CastDecision;
import dev.doomforge.sorcery.core.CastFlag;
import dev.doomforge.sorcery.core.CastRules;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** The arcane bolt of the player, the only spell of the simulator: its charge does not hold the feet back. */
final class Bolts {
    /** A rival sees it this many ticks before it arrives, and from this near: {@code RivalEyes}. */
    private static final double SOON_TICKS = 7;
    private static final double SEEN_FROM = 8;

    private static final class Bolt {
        private final float damage;
        private final boolean full;
        private double left;

        private Bolt(float damage, boolean full, double left) {
            this.damage = damage;
            this.full = full;
            this.left = left;
        }
    }

    private final PlayerSim sim;
    private final SorceryTuning tuning = SorceryTuning.defaults();
    private final SorceryState essence = SorceryState.full(tuning);
    private final List<Bolt> flying = new ArrayList<>();
    private long chargesFrom = -1;

    Bolts(PlayerSim sim) { this.sim = sim; }

    /** The key goes down. */
    void charge() {
        if (chargesFrom < 0 && BoltMath.maxAffordableCharge(essence.essence(), tuning) == tuning.boltChargeTicks()) {
            chargesFrom = sim.now;
        }
    }

    boolean charging() { return chargesFrom >= 0; }

    boolean full() { return charging() && sim.now - chargesFrom >= tuning.boltChargeTicks(); }

    /** The key goes up. */
    void release() {
        if (!charging()) return;
        int charge = (int) Math.min(tuning.boltChargeTicks(), sim.now - chargesFrom);
        chargesFrom = -1;
        CastDecision cast = CastRules.decide(Spell.BOLT, charge, essence, EnumSet.noneOf(CastFlag.class), tuning);
        if (!cast.accepted()) return;
        essence.record(Spell.BOLT, cast.cost(), tuning);
        flying.add(new Bolt(BoltMath.damage(charge, tuning), charge >= tuning.boltChargeTicks(), sim.distance()));
        sim.tally.bolts++;
    }

    boolean incoming() {
        return sim.front() && flying.stream().anyMatch(b -> b.left <= SEEN_FROM && b.left / tuning.boltSpeed() < SOON_TICKS);
    }

    void tick() {
        essence.tick(tuning);
        for (Bolt b : List.copyOf(flying)) {
            b.left -= tuning.boltSpeed();
            if (b.left > 0) continue;
            flying.remove(b);
            Answer answer = sim.mind.answer(new Hit(b.full ? BlowKind.CHARGED_BOLT : BlowKind.BOLT, WeaponKind.NORMAL, 0,
                    sim.front(), 0), sim.now);
            sim.apply(answer);
            if (answer.result() == BlowResult.LANDS && !answer.dodges()) sim.hurtFoe(b.damage);
        }
    }
}
