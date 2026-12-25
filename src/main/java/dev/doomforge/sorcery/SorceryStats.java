package dev.doomforge.sorcery;

import dev.doomforge.config.ProgressConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.GearAttributes;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.core.SorceryTuning;
import net.minecraft.world.entity.player.Player;

/** The sorcery numbers of one player: the server's config plus what their equipment and the tree add. The same on both sides. */
public final class SorceryStats {
    private SorceryStats() {
    }

    public static SorceryTuning tuning(Player player) {
        SorceryTuning base = ServerConfig.sorcery();
        float well = Abilities.has(player, Ability.ESSENCE_WELL) ? ProgressConfig.essenceWell() : 0;
        return base.withMaxEssence(base.maxEssence() + well + (float) player.getAttributeValue(GearAttributes.MAX_ESSENCE))
                .withRegenPerSecond(base.regenPerSecond() * (float) player.getAttributeValue(GearAttributes.ESSENCE_REGEN));
    }
}
