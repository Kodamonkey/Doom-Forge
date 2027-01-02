package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The lessons of the Small Anvil. Part of {@link ServerConfig#SPEC}: until that has loaded there are none. */
public final class LessonConfig {
    private static ModConfigSpec.BooleanValue enabled;

    private LessonConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("lessons");
        enabled = b.comment("The lessons of the Small Anvil. Off: none is given nor offered. The abilities of the tree can still be tried there.",
                        "They are about the new combat (combat.newCore) and wait for it, and nothing of this is open while the saga is off.")
                .define("enabled", true);
        b.pop();
    }

    public static boolean enabled() {
        return SagaConfig.enabled() && enabled.get();
    }

    /** Whether they can be given: what they teach is there. */
    public static boolean open() {
        return enabled() && ServerConfig.newCore();
    }
}
