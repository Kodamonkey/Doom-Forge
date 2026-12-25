package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The tombstone and its light. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class GraveConfig {
    private GraveConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("grave");
        b.pop();
    }
}
