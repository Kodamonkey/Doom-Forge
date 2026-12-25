package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Deep Forge and the last smith. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class DeepConfig {
    private DeepConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("deep");
        b.pop();
    }
}
