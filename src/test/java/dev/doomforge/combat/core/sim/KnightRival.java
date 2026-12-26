package dev.doomforge.combat.core.sim;

import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Hit;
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

    @Override
    public double away() { return 6; }

    @Override
    public Answer answer(Mind mind, Strike s, long now) {
        return mind.answer(new Hit(BlowKind.of(s.move()), s.weapon(), s.place(), s.front(), s.age(), s.toll()), now);
    }
}
