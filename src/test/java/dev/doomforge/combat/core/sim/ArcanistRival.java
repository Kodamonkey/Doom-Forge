package dev.doomforge.combat.core.sim;

import dev.doomforge.rival.core.ArcanistMind;
import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;

/** The Renegade Arcanist. */
public record ArcanistRival(ArcanistTuning tuning) implements Rival {
    public static ArcanistRival defaults() { return new ArcanistRival(ArcanistTuning.defaults()); }

    @Override
    public Mind mind(Chance chance, long now) { return new ArcanistMind(tuning, chance, now); }

    @Override
    public RivalBody body() { return tuning.body(); }

    /** Nobody has a flask yet. */
    @Override
    public Gear gear() { return new Gear(Weapon.IRON, 15, 0, 0); }

    @Override
    public double away() { return 11; }

    @Override
    public Foe enter(PlayerSim p) { return new CasterFoe(p, this, new ArcanistMind(tuning, p::luck, p.now)); }
}
