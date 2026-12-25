package dev.doomforge.progress;

import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** What a player has achieved. Kept on death. */
public final class Progress {
    private Progress() {
    }

    /** Gives the embers this source is worth, as long as it still gives any to this player, and tells them. */
    public static void award(ServerPlayer player, EmberSource source) {
    }

    public static void grantSeal(ServerPlayer player, Seal seal) {
    }

    public static boolean hasSeal(Player player, Seal seal) {
        return false;
    }
}
