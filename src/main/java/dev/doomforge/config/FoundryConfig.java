package dev.doomforge.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The sunken foundry. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class FoundryConfig {
    private static final float DEFAULT_JET_DAMAGE = 5;

    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.DoubleValue jetDamage;

    private FoundryConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("foundry");
        enabled = b.comment("Whether sunken foundries appear in land that is still to be explored.").define("enabled", true);
        jetDamage = b.comment("Damage of one burst of a fire jet. Armor counts.")
                .defineInRange("jetDamage", DEFAULT_JET_DAMAGE, 0.0, 100.0);
        b.pop();
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static boolean enabled() {
        return !loaded() || enabled.get();
    }

    public static float jetDamage() {
        return loaded() ? jetDamage.get().floatValue() : DEFAULT_JET_DAMAGE;
    }
}
