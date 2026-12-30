package dev.doomforge.combat.core.sim;

import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.KnightMind;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;

/** The Rune Knight. */
public record KnightRival(KnightTuning tuning) implements Rival {
    /** As it is without the new core. */
    public static KnightRival defaults() { return new KnightRival(KnightTuning.defaults()); }

    public static KnightRival newCore() { return new KnightRival(KnightTuning.defaults().withNewCore()); }

    @Override
    public Mind mind(Chance chance, long now) { return new KnightMind(tuning, chance, now); }

    @Override
    public RivalBody body() { return tuning.body(); }

    /** Nobody has a flask yet. */
    @Override
    public Gear gear() { return new Gear(Weapon.IRON, 15, 0, 0); }

    @Override
    public double away() { return 6; }
}
