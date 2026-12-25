package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboFlag;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** What both sides share of the plunge: a blow with the weapon ahead that falls on whoever is below. */
public final class Plunge {
    public static final CombatSounds.Cue DIVE = new CombatSounds.Cue(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.5F, 1.35F);
    /** Steel, stone and weight. */
    public static final List<CombatSounds.Cue> LANDING = List.of(new CombatSounds.Cue(SoundEvents.ANVIL_LAND, 0.35F, 0.6F),
            new CombatSounds.Cue(SoundEvents.MACE_SMASH_GROUND, 0.9F, 0.8F));
    private static final Set<ComboFlag> BUSY = EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE,
            ComboFlag.USING_ITEM, ComboFlag.HOLDING_SPELL, ComboFlag.LOCKED);

    private Plunge() {
    }

    /** Hands that can do nothing with a weapon now. A hit in progress is no obstacle: the plunge cuts it. */
    public static boolean busy(Set<ComboFlag> flags) {
        return flags.stream().anyMatch(BUSY::contains);
    }

    /** Nothing to stand on for this many blocks under the player's feet. */
    public static boolean clearBelow(Player player, double blocks) {
        AABB box = player.getBoundingBox();
        return player.level().noCollision(player, new AABB(box.minX, box.minY - blocks, box.minZ, box.maxX, box.minY, box.maxZ));
    }

    /** Whatever ends a plunge before the ground, without a blow. */
    public static boolean broken(Player player) {
        return !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping()
                || player.getAbilities().flying || player.isFallFlying() || player.isInWater() || player.isInLava()
                || player.onClimbable();
    }
}
