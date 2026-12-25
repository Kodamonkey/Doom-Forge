package dev.doomforge.progress;

import dev.doomforge.progress.core.Ability;
import net.minecraft.world.entity.player.Player;

/** The only place that answers whether a player knows something. The same on both sides. */
public final class Abilities {
    private Abilities() {
    }

    public static boolean has(Player player, Ability ability) {
        return true;
    }
}
