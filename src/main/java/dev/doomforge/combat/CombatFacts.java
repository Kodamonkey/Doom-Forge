package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Stagger;
import dev.doomforge.mobility.MobilityAttachments;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.world.entity.player.Player;

/** Reads from the player what the combo rules need. The same on both sides. */
public final class CombatFacts {
    private CombatFacts() {
    }

    /** {@code holdingSpell} comes from outside because each side tracks the charges its own way. */
    public static Set<ComboFlag> read(Player player, boolean holdingSpell) {
        Set<ComboFlag> flags = EnumSet.noneOf(ComboFlag.class);
        if (!CombatWeapons.isComboWeapon(player.getMainHandItem())) {
            flags.add(ComboFlag.NO_WEAPON);
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping() || player.isPassenger()
                || player.isUnderWater()) {
            flags.add(ComboFlag.BAD_STATE);
        }
        if (player.isUsingItem()) {
            flags.add(ComboFlag.USING_ITEM);
        }
        if (holdingSpell) {
            flags.add(ComboFlag.HOLDING_SPELL);
        }
        if (!player.level().isClientSide() && Stagger.active(player) || MobilityAttachments.state(player).plunging()) {
            flags.add(ComboFlag.LOCKED);
        }
        long now = player.level().getGameTime();
        if (MobilityAttachments.state(player).dashPushActive(now, ServerConfig.tuning())
                && !MobilityAttachments.state(player).handsFree(now)) {
            flags.add(ComboFlag.DASHING);
        }
        return flags;
    }
}
