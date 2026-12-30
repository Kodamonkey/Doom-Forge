package dev.doomforge.config;

import dev.doomforge.mobility.core.Parkour;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Hanging from edges and going over low walls. Part of {@link ServerConfig#SPEC}. */
public final class ParkourConfig {
    private static ModConfigSpec.EnumValue<Parkour> world;

    private ParkourConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("parkour");
        world = b.comment("Where whoever has learnt it from the saga hangs from edges and goes over low walls. It needs combat.newCore.",
                "ALL: everywhere. SAGA: only in the places of the saga, which cannot be crossed without it.")
                .defineEnum("world", Parkour.ALL);
        b.pop();
    }

    public static Parkour world() {
        return ServerConfig.SPEC.isLoaded() ? world.get() : Parkour.ALL;
    }
}
