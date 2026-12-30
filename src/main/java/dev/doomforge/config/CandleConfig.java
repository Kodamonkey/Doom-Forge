package dev.doomforge.config;

import dev.doomforge.candle.core.Soldier;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The soldiers of the candle. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class CandleConfig {
    private record Entry(ModConfigSpec.BooleanValue enabled, ModConfigSpec.DoubleValue health, ModConfigSpec.DoubleValue damage) {}

    private static final Map<Soldier, Entry> ENTRIES = new EnumMap<>(Soldier.class);
    private static ModConfigSpec.BooleanValue bell;

    private CandleConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("foes");
        for (Soldier who : Soldier.values()) {
            b.push(who.id());
            ENTRIES.put(who, new Entry(
                    b.comment("Whether it appears by itself. Spawn eggs and commands always work.").define("enabled", true),
                    b.comment("Health of the ones that appear from now on.").defineInRange("health", who.health(), 1.0, 1000.0),
                    b.comment("Damage of its commonest blow in Normal, for the ones that appear from now on. The others go with it.")
                            .defineInRange("damage", who.damage(), 0.0, 100.0)));
            if (who == Soldier.SERGEANT) {
                bell = b.comment("It rings its bell once in a fight, and others come. Any hit cuts it short.").define("bell", true);
            }
            b.pop();
        }
        b.pop();
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static boolean enabled(Soldier who) {
        return !loaded() || ENTRIES.get(who).enabled.get();
    }

    public static double health(Soldier who) {
        return loaded() ? ENTRIES.get(who).health.get() : who.health();
    }

    public static double damage(Soldier who) {
        return loaded() ? ENTRIES.get(who).damage.get() : who.damage();
    }

    public static boolean bell() {
        return !loaded() || bell.get();
    }
}
