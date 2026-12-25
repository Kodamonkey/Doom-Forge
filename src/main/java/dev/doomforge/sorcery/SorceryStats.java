package dev.doomforge.sorcery;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.GearAttributes;
import dev.doomforge.sorcery.core.SorceryTuning;
import net.minecraft.world.entity.player.Player;

/** The sorcery numbers of one player: the server's config plus what their equipment adds. The same on both sides. */
public final class SorceryStats {
    private SorceryStats() {
    }

    public static SorceryTuning tuning(Player player) {
        SorceryTuning base = ServerConfig.sorcery();
        return base.withMaxEssence(base.maxEssence() + (float) player.getAttributeValue(GearAttributes.MAX_ESSENCE))
                .withRegenPerSecond(base.regenPerSecond() * (float) player.getAttributeValue(GearAttributes.ESSENCE_REGEN));
    }
}
