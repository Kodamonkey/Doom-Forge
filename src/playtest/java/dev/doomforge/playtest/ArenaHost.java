package dev.doomforge.playtest;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * {@code ./gradlew runArena}: opens a new flat world with the arena in it and leaves the player alone. Nothing here
 * presses a key. The options of the game, sound and keys among them, stay from one time to the next.
 */
final class ArenaHost {
    static final boolean WANTED = Boolean.getBoolean("doomforge.arena");
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String WORLD = "arena";

    private final Minecraft mc = Minecraft.getInstance();
    private final ArenaFall fall = new ArenaFall();
    private boolean opened;
    private ArenaGame game;

    ArenaHost() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> tick());
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
    }

    private void tick() {
        if (!opened && mc.getOverlay() == null && mc.screen != null) {
            opened = true;
            open();
        }
        fall.tick(mc.player);
    }

    private void open() {
        mc.options.onboardAccessibility = false;
        mc.options.tutorialStep = TutorialSteps.NONE;
        try {
            FreshWorld.deleteOld(mc.gameDirectory.toPath().toAbsolutePath().normalize(), "saves");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        GameRules rules = FreshWorld.quietRules();
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true, null);
        rules.getRule(GameRules.RULE_DOMOBLOOT).set(false, null);
        FreshWorld.flat(mc, WORLD, rules);
    }

    /** Also after leaving to the title and coming back: the world is another one, and the room begins again. */
    private void tick(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        ServerLevel level = server.overworld();
        if (game == null || game.level != level) {
            BlockPos spawn = level.getSharedSpawnPos();
            game = new ArenaGame(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, spawn));
            LOGGER.info("The arena is ready");
        }
        game.tick(players.getFirst());
    }
}
