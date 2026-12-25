package dev.doomforge.config;

import dev.doomforge.grave.core.MapCorner;
import dev.doomforge.grave.core.MapMode;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The round map. Part of {@link ClientConfig#SPEC}: until that has loaded, answer with the built-in defaults. */
public final class MapConfig {
    private static final MapMode DEFAULT_MODE = MapMode.NORMAL;
    private static final int DEFAULT_SIZE = 80;
    private static final MapCorner DEFAULT_CORNER = MapCorner.TOP_RIGHT;
    private static ModConfigSpec.EnumValue<MapMode> mode;
    private static ModConfigSpec.IntValue size;
    private static ModConfigSpec.EnumValue<MapCorner> corner;

    private MapConfig() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.push("map");
        mode = b
                .comment("How the map shows. The map key (M) changes it too: normal, big and off.")
                .defineEnum("mode", DEFAULT_MODE);
        size = b
                .comment("Width of the normal map in interface points; the big one is twice as wide.",
                        "It gets smaller by itself where it would reach the boss bar or the hotbar.")
                .defineInRange("size", DEFAULT_SIZE, 48, 160);
        corner = b
                .comment("The corner of the screen it sits in.")
                .defineEnum("corner", DEFAULT_CORNER);
        b.pop();
    }

    public static MapMode mode() {
        return ClientConfig.SPEC.isLoaded() ? mode.get() : DEFAULT_MODE;
    }

    /** Also writes it, so that the next session starts with the same map. */
    public static void setMode(MapMode chosen) {
        if (ClientConfig.SPEC.isLoaded()) {
            mode.set(chosen);
            mode.save();
        }
    }

    public static int size() {
        return ClientConfig.SPEC.isLoaded() ? size.get() : DEFAULT_SIZE;
    }

    public static MapCorner corner() {
        return ClientConfig.SPEC.isLoaded() ? corner.get() : DEFAULT_CORNER;
    }
}
