package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The tombstone and its light. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class GraveConfig {
    private static final boolean DEFAULT_ENABLED = true;
    private static final double DEFAULT_REACH = 1.5;
    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.DoubleValue reach;

    private GraveConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("grave");
        enabled = b
                .comment("Keep the things and the experience of a dead player together in a tombstone that only they can touch.",
                        "Off: they drop as in Minecraft. Tombstones already standing can still be picked up.")
                .define("enabled", DEFAULT_ENABLED);
        reach = b
                .comment("How near, in blocks, the owner has to pass to get everything back.")
                .defineInRange("reach", DEFAULT_REACH, 0.5, 6.0);
        b.pop();
    }

    public static boolean enabled() {
        return ServerConfig.SPEC.isLoaded() ? enabled.get() : DEFAULT_ENABLED;
    }

    public static double reach() {
        return ServerConfig.SPEC.isLoaded() ? reach.get() : DEFAULT_REACH;
    }
}
