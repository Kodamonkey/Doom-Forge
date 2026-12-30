package dev.doomforge.playtest;

import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.ServerConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The settings that the levers of the arena and some scenes move. They change at once and are not written to disk. */
final class ArenaSettings {
    private static final String NEW_CORE = "combat.newCore";
    private static final String COMBAT = "combat.combatEnabled";
    private static final String GUARD = "combat.guardEnabled";
    private static final String MURK = "murk.enabled";
    private static final String IMPACT_PAUSE = "camera.impactPause";

    private ArenaSettings() {
    }

    static void newCore(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, NEW_CORE).set(on);
    }

    static void combat(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, COMBAT).set(on);
    }

    static void guard(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, GUARD).set(on);
    }

    static void murk(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, MURK).set(on);
    }

    /** 0, none; 1, as designed; 2, twice as long. */
    static void impactPause(double times) {
        ArenaSettings.<Double>setting(ClientConfig.SPEC, IMPACT_PAUSE).set(times);
    }

    /** As the mod comes; with {@code -Pcore=new}, the new core is on in every scene that does not say otherwise. */
    static void standard() {
        restore(setting(ServerConfig.SPEC, NEW_CORE));
        if (System.getProperty("doomforge.playtest.core", "").equals("new")) {
            newCore(true);
        }
        restore(setting(ServerConfig.SPEC, COMBAT));
        restore(setting(ServerConfig.SPEC, GUARD));
        restore(setting(ServerConfig.SPEC, MURK));
        restore(setting(ClientConfig.SPEC, IMPACT_PAUSE));
    }

    private static <T> void restore(ModConfigSpec.ConfigValue<T> setting) {
        setting.set(setting.getDefault());
    }

    private static <T> ModConfigSpec.ConfigValue<T> setting(ModConfigSpec spec, String path) {
        return spec.getValues().get(path);
    }
}
