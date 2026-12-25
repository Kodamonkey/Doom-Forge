package dev.doomforge.config;

import dev.doomforge.DoomForge;
import dev.doomforge.bestiary.core.Creature;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The creatures of the fog and the ruins. Part of {@link ServerConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class BestiaryConfig {
    private record Entry(ModConfigSpec.BooleanValue enabled, ModConfigSpec.DoubleValue health,
            ModConfigSpec.DoubleValue damage) {}

    private static final Map<Creature, Entry> ENTRIES = new EnumMap<>(Creature.class);

    private BestiaryConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("bestiary");
        for (Creature creature : Creature.values()) {
            b.push(creature.id());
            ENTRIES.put(creature, new Entry(
                    b.comment("Whether it appears by itself. Spawn eggs and commands always work.").define("enabled", true),
                    b.comment("Health of the ones that appear from now on.")
                            .defineInRange("health", creature.health(), 1.0, 1000.0),
                    b.comment("Damage of its blow in Normal, for the ones that appear from now on.")
                            .defineInRange("damage", creature.damage(), 0.0, 100.0)));
            b.pop();
        }
        b.pop();
    }

    private static boolean loaded() {
        return ServerConfig.SPEC.isLoaded();
    }

    public static boolean enabled(Creature creature) {
        return !loaded() || ENTRIES.get(creature).enabled.get();
    }

    public static double health(Creature creature) {
        return loaded() ? ENTRIES.get(creature).health.get() : creature.health();
    }

    public static double damage(Creature creature) {
        return loaded() ? ENTRIES.get(creature).damage.get() : creature.damage();
    }

    /** False only for one of these creatures while it is switched off. */
    public static boolean allows(ResourceLocation type) {
        if (type.getNamespace().equals(DoomForge.MOD_ID)) {
            for (Creature creature : Creature.values()) {
                if (creature.id().equals(type.getPath())) {
                    return enabled(creature);
                }
            }
        }
        return true;
    }
}
