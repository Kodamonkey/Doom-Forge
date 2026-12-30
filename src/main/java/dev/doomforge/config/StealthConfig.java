package dev.doomforge.config;

import dev.doomforge.foe.core.Stealth;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Creeping up on enemies. Part of {@link ServerConfig#SPEC}: until that has loaded they see as in Minecraft. */
public final class StealthConfig {
    private static ModConfigSpec.EnumValue<Stealth> world;

    private StealthConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("stealth");
        world = b.comment("Unfinished: enemies look ahead, hear, doubt before they find you out and can lose you, and you walk faster while crouching.",
                "ALL: everywhere. CAMPS: only in the camps. OFF: they see as in Minecraft.")
                .defineEnum("world", Stealth.OFF);
        b.pop();
    }

    public static Stealth world() {
        return ServerConfig.SPEC.isLoaded() ? world.get() : Stealth.OFF;
    }
}
