package dev.doomforge.config;

import dev.doomforge.rival.core.ClavoTuning;
import dev.doomforge.rival.core.RivalBody;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Clavo and his bridge. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class ClavoConfig {
    private static ModConfigSpec.BooleanValue enabled;
    private static ModConfigSpec.DoubleValue health;
    private static ModConfigSpec.DoubleValue damage;

    private ClavoConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        ClavoTuning t = ClavoTuning.defaults();
        b.push("foes").push("clavo");
        enabled = b.comment("Whether his bridge is built and he waits on it. Only with the saga. A bridge that is already there stays.")
                .define("enabled", true);
        health = b.comment("His health the next time that he appears.").defineInRange("health", t.body().health(), 30.0, 1000.0);
        damage = b.comment("Damage of any of his blows in Normal. He never kills.").defineInRange("damage", (double) t.damage(), 0.0, 100.0);
        b.pop(2);
    }

    public static boolean enabled() {
        return StoryConfig.enabled() && enabled.get();
    }

    public static ClavoTuning tuning() {
        ClavoTuning t = ClavoTuning.defaults();
        if (!ServerConfig.SPEC.isLoaded()) {
            return t;
        }
        return new ClavoTuning(new RivalBody(health.get(), t.body().armor(), t.body().speed(), t.body().rush()), damage.get().floatValue());
    }
}
