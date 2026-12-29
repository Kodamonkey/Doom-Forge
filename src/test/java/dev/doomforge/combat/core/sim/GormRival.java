package dev.doomforge.combat.core.sim;

import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.GormMind;
import dev.doomforge.rival.core.GormTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

/** Gorm, in his hall with its six pillars. His numbers are the same with the new core. */
public record GormRival(GormTuning tuning) implements Rival {
    public static GormRival defaults() { return new GormRival(GormTuning.defaults()); }

    @Override
    public Mind mind(Chance chance, long now) { return new GormMind(tuning, chance, now); }

    @Override
    public RivalBody body() { return tuning.body(); }

    /** An iron sword with some temper, or one of vesperite. */
    @Override
    public Gear gear() { return new Gear(new Weapon(Weapon.IRON.kind(), 7.5), 15, 0, 4); }

    @Override
    public double away() { return 13; }

    @Override
    public int longest() { return 20 * 60 * 15; }

    /** Two streams, one for the player and what falls and one for his mind. */
    @Override
    public RandomGenerator dice(long seed) { return new SplittableRandom(seed).split(); }

    @Override
    public Foe enter(PlayerSim p) {
        SplittableRandom root = new SplittableRandom(p.seed);
        root.split();
        SplittableRandom his = root.split();
        return new GormFoe(p, tuning, new GormMind(tuning, () -> (float) his.nextDouble(), p.now));
    }
}
