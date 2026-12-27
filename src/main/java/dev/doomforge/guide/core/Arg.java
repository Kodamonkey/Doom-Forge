package dev.doomforge.guide.core;

/** Something that goes inside a sentence of the guide and that only the game knows. */
public sealed interface Arg {
    /** The key that the player has set for this, by its name in the options. */
    record Key(String name) implements Arg {
    }

    /** Words that are already on another screen, so that both always say the same. */
    record Word(String key) implements Arg {
    }

    /** A number of this world: its settings may have changed it. */
    enum Fact implements Arg {
        SEALS, ALL_SEALS, EMBERS,
        CHAIN_HITS, STREAK_HITS, CRITICAL_TIMES,
        FORGE_TIMES, HEART_TIMES, RIVAL_TIMES, GUARDIAN_EMBERS, LAST_EMBERS,
        ORE_TOP, ORE_BEST, FLASK_DRINKS, FLASK_HEARTS, TEMPER_LEVELS, TEMPER_PERCENT, TEMPER_INGOTS, SET_PERCENT,
        MURK_TOP, MURK_SAFE, BREATH_MINUTES, BREATH_REFILL, MURK_HEARTS, LANTERN_BLOCKS, FORGE_BLOCKS, HEART_BLOCKS
    }
}
