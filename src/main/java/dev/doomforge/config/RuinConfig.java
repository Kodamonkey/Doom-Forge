package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The ruins and what sleeps in them. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class RuinConfig {
    private static ModConfigSpec.BooleanValue structures;
    private static ModConfigSpec.BooleanValue traps;

    private RuinConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("ruins");
        structures = b.comment("Whether ruins appear in new land. Those already there stay.").define("structures", true);
        traps = b.comment("Whether the embers left in them wake anybody. Without them no guardian comes out either.")
                .define("traps", true);
        b.pop();
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static boolean structures() {
        return !loaded() || structures.get();
    }

    public static boolean traps() {
        return !loaded() || traps.get();
    }
}
