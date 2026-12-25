package dev.doomforge.progress;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.progress.core.Ability;
import net.minecraft.world.entity.player.Player;

/**
 * The only place that answers whether a player knows something. The same on both sides, but a client only knows
 * about its own player: ask the server, or send what has to be seen, for anybody else.
 */
public final class Abilities {
    private Abilities() {
    }

    public static boolean has(Player player, Ability ability) {
        return !ProgressConfig.enabled() || ProgressAttachments.of(player).state().knows(ability);
    }
}
