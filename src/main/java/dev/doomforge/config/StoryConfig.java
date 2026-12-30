package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The scenes of the saga. Part of {@link ServerConfig#SPEC}: until that has loaded nobody says anything. */
public final class StoryConfig {
    private static ModConfigSpec.BooleanValue enabled;

    private StoryConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("story");
        enabled = b.comment("The scenes and the missions of the saga. Off: nobody says anything, and what is learnt comes at the forges.",
                        "Nothing of it happens either while the saga is off.")
                .define("scenes", true);
        b.pop();
    }

    public static boolean enabled() {
        return SagaConfig.enabled() && enabled.get();
    }
}
