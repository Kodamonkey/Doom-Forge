package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.Footwork;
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

    /** For the attack. {@code holdingSpell} comes from outside because each side tracks the charges its own way. */
    public static Set<ComboFlag> read(Player player, boolean holdingSpell, long now) {
        return read(player, holdingSpell, ServerConfig.newCore() ? feet(player).holds(Action.STRIKE, now) : dashes(player));
    }

    /** For the raised guard, which the feet let go of sooner or later than the attack with the new core. */
    public static Set<ComboFlag> readForGuard(Player player, boolean holdingSpell, long now) {
        return read(player, holdingSpell, ServerConfig.newCore() ? feet(player).holdsStance(now) : dashes(player));
    }

    private static Footwork feet(Player player) {
        return CombatAttachments.data(player).feet;
    }

    private static boolean dashes(Player player) {
        return MobilityAttachments.state(player).dashPushActive(player.level().getGameTime(), ServerConfig.tuning());
    }

    private static Set<ComboFlag> read(Player player, boolean holdingSpell, boolean dashing) {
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
        if (!player.level().isClientSide() && Stagger.active(player)
                || MobilityAttachments.state(player).plunging() && !ServerConfig.newCore()) { // Else the feet hold it.
            flags.add(ComboFlag.LOCKED);
        }
        if (dashing) {
            flags.add(ComboFlag.DASHING);
        }
        return flags;
    }
}
