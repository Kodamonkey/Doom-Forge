package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Warned blows, group turns and staggers. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class FoeConfig {
    private FoeConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("enemies");
        b.pop();
    }
}
