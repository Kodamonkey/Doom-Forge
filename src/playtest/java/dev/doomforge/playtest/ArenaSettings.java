package dev.doomforge.playtest;

import dev.doomforge.candle.core.Soldier;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.mobility.core.Parkour;
import dev.doomforge.saga.core.Gift;
import net.neoforged.neoforge.common.ModConfigSpec;

/** The settings that the levers of the arena and some scenes move. They change at once and are not written to disk. */
final class ArenaSettings {
    private static final String NEW_CORE = "combat.newCore";
    private static final String COMBAT = "combat.combatEnabled";
    private static final String GUARD = "combat.guardEnabled";
    private static final String HIGH_SWEEPS = "enemies.highSweeps";
    private static final String MURK = "murk.enabled";
    private static final String SAGA = "saga.enabled";
    private static final String GIFTS = "saga.gifts.";
    private static final String STORY = "story.scenes";
    private static final String LESSONS = "lessons.enabled";
    private static final String STEALTH = "stealth.world";
    private static final String PARKOUR = "parkour.world";
    private static final String FOES = "foes.";
    private static final String BELL = FOES + Soldier.SERGEANT.id() + ".bell";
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

    static void highSweeps(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, HIGH_SWEEPS).set(on);
    }

    /** Whether this soldier of the candle appears by itself. */
    static void foe(Soldier who, boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, FOES + who.id() + ".enabled").set(on);
    }

    static void bell(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, BELL).set(on);
    }

    static void murk(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, MURK).set(on);
    }

    static void saga(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, SAGA).set(on);
    }

    static void story(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, STORY).set(on);
    }

    static void lessons(boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, LESSONS).set(on);
    }

    static void stealth(Stealth where) {
        ArenaSettings.<Stealth>setting(ServerConfig.SPEC, STEALTH).set(where);
    }

    static void parkour(Parkour where) {
        ArenaSettings.<Parkour>setting(ServerConfig.SPEC, PARKOUR).set(where);
    }

    /**
     * On the disk as well, as whoever edits the file: so that it is still so when a world opens. Put it back. The game reads
     * the file again half a second later and takes every setting from it: a scene must not end before that, or the next one
     * loses its own.
     */
    static void sagaForGood(boolean on) {
        saga(on);
        setting(ServerConfig.SPEC, SAGA).save();
    }

    /** The same for both, for whoever closes the world in the middle of a lesson. */
    static void lessonsForGood(boolean on) {
        newCore(on);
        sagaForGood(on);
    }

    static void gift(Gift gift, boolean on) {
        ArenaSettings.<Boolean>setting(ServerConfig.SPEC, GIFTS + gift.id()).set(on);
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
        restore(setting(ServerConfig.SPEC, HIGH_SWEEPS));
        for (Soldier who : Soldier.values()) {
            restore(setting(ServerConfig.SPEC, FOES + who.id() + ".enabled"));
        }
        restore(setting(ServerConfig.SPEC, BELL));
        restore(setting(ServerConfig.SPEC, MURK));
        restore(setting(ServerConfig.SPEC, SAGA));
        restore(setting(ServerConfig.SPEC, STORY));
        restore(setting(ServerConfig.SPEC, LESSONS));
        restore(setting(ServerConfig.SPEC, STEALTH));
        restore(setting(ServerConfig.SPEC, PARKOUR));
        for (Gift gift : Gift.values()) {
            restore(setting(ServerConfig.SPEC, GIFTS + gift.id()));
        }
        restore(setting(ClientConfig.SPEC, IMPACT_PAUSE));
    }

    private static <T> void restore(ModConfigSpec.ConfigValue<T> setting) {
        setting.set(setting.getDefault());
    }

    private static <T> ModConfigSpec.ConfigValue<T> setting(ModConfigSpec spec, String path) {
        return spec.getValues().get(path);
    }
}
