package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The tree, the forges, the flask and tempering. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class ProgressConfig {
    private ProgressConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("progression");
        b.pop();
    }
}
