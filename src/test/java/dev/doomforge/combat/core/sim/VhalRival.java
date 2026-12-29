package dev.doomforge.combat.core.sim;

import dev.doomforge.deep.core.EchoRule;
import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.deep.core.VhalMind;
import dev.doomforge.deep.core.VhalTuning;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Vhal, in the hall of the Deep Forge. His numbers are the same with the new core.
 *
 * @param echo how many times he has been beaten before
 */
public record VhalRival(VhalTuning tuning, int echo) implements Rival {
    public static VhalRival defaults() { return new VhalRival(VhalTuning.defaults(), 0); }

    /** He thinks in a way of his own: {@link VhalMind}. */
    @Override
    public Mind mind(Chance chance, long now) { throw new UnsupportedOperationException(); }

    /** Blocks per second with the hammer and with the blade. */
    @Override
    public RivalBody body() { return new RivalBody(tuning.health(), tuning.armor(), 4.2, 5.4); }

    /** The sword of the forge with some temper, and vesperite. */
    @Override
    public Gear gear() { return new Gear(new Weapon(Weapon.IRON.kind(), 8.6), 18, 1, 4); }

    @Override
    public double away() { return 11; }

    @Override
    public int longest() { return 20 * 60 * 20; }

    @Override
    public RandomGenerator dice(long seed) { return new Random(seed); }

    @Override
    public double strawCritical() { return 2.7; }

    @Override
    public Foe enter(PlayerSim p) {
        VhalBlows blows = new VhalBlows(EchoRule.defaults().harm(echo) * tuning.harm());
        return new VhalFoe(p, tuning, EchoRule.defaults().health(echo), blows, new VhalMind(blows, new Random(p.seed * 31 + 7)));
    }
}
