package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The creatures of the fog and the ruins. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class BestiaryConfig {
    private BestiaryConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("bestiary");
        b.pop();
    }
}
