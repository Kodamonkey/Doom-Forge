package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.GuardMath;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.StreakState;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.stamina.core.StaminaState;
import java.util.EnumSet;
import java.util.Set;

/** The body of the player: what its keys do. One kind for the rules of today and another for the new core. */
abstract class Hands {
    static final Set<ComboFlag> NONE = EnumSet.noneOf(ComboFlag.class);

    final PlayerSim sim;
    final MobilityTuning mobility = MobilityTuning.defaults();
    final ComboState combo = new ComboState();
    final GuardState guard = new GuardState();
    final StreakState streak = new StreakState();
    final Blades blades;
    StaminaState breath;
    int seq;
    /** Where the player stood when the last dash began. */
    double dashFromX;
    double dashFromZ;

    Hands(PlayerSim sim) {
        this.sim = sim;
        blades = new Blades(sim, this);
        breath = StaminaState.full(sim.stamina);
    }

    final float dashCost() { return mobility.cost(MobilityMove.DASH); }

    /** The attack button, held down and pressed on this tick. */
    abstract void attack(boolean held);

    /** False if it is refused at once. Each unit is blocks per tick. */
    abstract boolean dash(double ux, double uz);

    abstract boolean roll(double ux, double uz);

    abstract void raiseGuard();

    boolean guardHeld() { return guard.held(); }

    void lowerGuard() { guard.hold(false); }

    /** Between what the player asks for and what the rival does. */
    abstract void tick();

    /** There is a critical to be had. */
    abstract boolean criticalReady();

    /** When the last dash began; long ago if there was none. */
    abstract long dashedAt();

    /** Ticks until a dash may begin. */
    abstract int dashIn();

    /** A dash keeps blows off. */
    abstract boolean protectedNow();

    /** How tall the player is for a blow. */
    double height() { return PlayerSim.TALL; }

    /** A blow of steel that a parry turns back. True if it did. */
    abstract boolean parries(Blow blow);

    /** The guard stops this blow, and that costs. True if it did. */
    final boolean guards(float damage) {
        guard.update(sim.now, heldBack(), striking(), sim.guards);
        if (!guard.up(sim.now, sim.guards)) return false;
        sim.tally.answer(Tally.Answered.GUARD);
        if (!breath.spend(GuardMath.cost(damage, 0, sim.guards), sim.stamina)) {
            guard.breakFor(sim.now, sim.guards.breakTicks());
            sim.tally.shattered++;
            shattered();
        }
        return true;
    }

    void shattered() {}

    final boolean striking() { return combo.active() || blades.active(); }

    /** What keeps the guard down on this tick. */
    Set<ComboFlag> heldBack() { return NONE; }

    /** A blow has just landed, neither steel nor skin met it, and the player began a dash this many ticks ago. */
    abstract void dodged(Blow blow, long ago);

    /** It would have caught whoever stayed where the last dash began. */
    final boolean wouldHaveHit(Blow blow) {
        return blow.shape().catches(sim.spot(dashFromX, dashFromZ, PlayerSim.TALL), PlayerSim.RIVAL_TALL);
    }
}
