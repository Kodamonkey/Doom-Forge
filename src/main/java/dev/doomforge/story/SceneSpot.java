package dev.doomforge.story;

import dev.doomforge.story.core.SceneScript;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * A place where a scene waits for whoever has not seen it. If they leave it half done it waits for them again. Nothing of it
 * is saved: it is registered once, while the mod loads, and asks each time where it is.
 *
 * @param where nothing while it is nowhere in this world
 * @param reach how near somebody has to come, in blocks
 * @param ready whether it may begin for this player: what has to have happened before
 * @param stage a new one for each time that it begins
 */
public record SceneSpot(SceneScript script, Function<MinecraftServer, Optional<GlobalPos>> where, double reach,
        Predicate<ServerPlayer> ready, Function<ServerPlayer, Stage> stage) {
}
