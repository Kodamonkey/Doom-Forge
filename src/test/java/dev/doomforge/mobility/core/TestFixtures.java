package dev.doomforge.mobility.core;

import java.util.EnumSet;

/** Shared helpers for the mobility core tests. */
final class TestFixtures {
    static final MobilityTuning T = MobilityTuning.defaults();

    private TestFixtures() {}

    static MobilityFacts facts(float stamina, long time, Flag... flags) {
        EnumSet<Flag> set = EnumSet.noneOf(Flag.class);
        for (Flag f : flags) set.add(f);
        return new MobilityFacts(set, stamina, 1.0f, time);
    }

    static MobilityState airborne(int ticks) {
        MobilityState s = new MobilityState();
        s.tickGround(true);
        for (int i = 0; i < ticks; i++) s.tickGround(false);
        return s;
    }
}
