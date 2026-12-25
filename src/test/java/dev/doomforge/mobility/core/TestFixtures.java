package dev.doomforge.mobility.core;

import dev.doomforge.progress.core.Ability;
import java.util.EnumSet;

/** Shared helpers for the mobility core tests. */
final class TestFixtures {
    static final MobilityTuning T = MobilityTuning.defaults();

    private TestFixtures() {}

    static MobilityFacts facts(float stamina, long time, Flag... flags) {
        EnumSet<Flag> set = EnumSet.noneOf(Flag.class);
        for (Flag f : flags) set.add(f);
        return new MobilityFacts(set, stamina, time, EnumSet.allOf(Ability.class), null);
    }

    /** Somebody who has learned nothing but this. */
    static MobilityFacts knowing(MobilityFacts facts, Ability... abilities) {
        EnumSet<Ability> known = EnumSet.noneOf(Ability.class);
        for (Ability a : abilities) known.add(a);
        return new MobilityFacts(facts.flags(), facts.stamina(), facts.gameTime(), known, facts.wall());
    }

    static MobilityState airborne(int ticks) {
        MobilityState s = new MobilityState();
        s.tickGround(true);
        for (int i = 0; i < ticks; i++) s.tickGround(false);
        return s;
    }
}
