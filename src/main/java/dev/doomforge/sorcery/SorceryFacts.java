package dev.doomforge.sorcery;

import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.sorcery.core.CastFlag;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.world.entity.player.Player;

/** Reads the facts about a player that block casting. Works on both sides. */
public final class SorceryFacts {
    private SorceryFacts() {
    }

    public static Set<CastFlag> read(Player player) {
        Set<CastFlag> flags = EnumSet.noneOf(CastFlag.class);
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            flags.add(CastFlag.BAD_STATE);
        }
        if (EpicFightBridge.isMovementLocked(player)) {
            flags.add(CastFlag.LOCKED);
        }
        if (player.isUsingItem()) {
            flags.add(CastFlag.USING_ITEM);
        }
        return flags;
    }
}
