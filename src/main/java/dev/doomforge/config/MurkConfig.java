package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The fog and what clears it. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class MurkConfig {
    private MurkConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("murk");
        b.pop();
    }
}
