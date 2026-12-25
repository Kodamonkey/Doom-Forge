package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The knight, the arcanist, the guardians and the revenge. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class RivalConfig {
    private RivalConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("rivals");
        b.pop();
    }
}
