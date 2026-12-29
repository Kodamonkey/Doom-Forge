package dev.doomforge.playtest;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Makes the throwaway worlds of the playtest and of the arena, and deletes those of the last time. */
final class FreshWorld {
    private FreshWorld() {
    }

    /** Nobody appears by themselves, the sun stands still, it never rains by itself and nothing is announced. */
    static GameRules quietRules() {
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, null);
        return rules;
    }

    static void flat(Minecraft mc, String name, GameRules rules) {
        open(mc, name, rules, new WorldOptions(1, false, false), WorldPresets.FLAT);
    }

    /** With its mountains, trees and structures. */
    static void landscape(Minecraft mc, String name, GameRules rules, long seed) {
        open(mc, name, rules, new WorldOptions(seed, true, false), WorldPresets.NORMAL);
    }

    private static void open(Minecraft mc, String name, GameRules rules, WorldOptions options, ResourceKey<WorldPreset> preset) {
        mc.createWorldOpenFlows().createFreshLevel(name, new LevelSettings(name, GameType.SURVIVAL, false,
                Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT), options,
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(preset).value().createWorldDimensions(),
                new TitleScreen());
    }

    /** Only inside our own folders: the run configurations point the game at build/playtest, build/playtest-N or build/arena. */
    static void deleteOld(Path game, String name) throws IOException {
        if (!game.getParent().endsWith("build") || !game.getFileName().toString().matches("playtest(-\\d+|-pair)?|arena")) {
            throw new IOException("refusing to clean " + game);
        }
        Path folder = game.resolve(name);
        if (Files.exists(folder)) {
            try (Stream<Path> files = Files.walk(folder)) {
                files.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            }
        }
    }
}
