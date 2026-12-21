package dev.doomforge.mobility;

import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.mobility.core.Flag;
import dev.doomforge.mobility.core.MobilityFacts;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Reads the facts the mobility rules need from a player. Common code: runs on both sides. */
public final class FactsReader {
    private FactsReader() {
    }

    public static MobilityFacts read(Player player) {
        Set<Flag> flags = EnumSet.noneOf(Flag.class);
        if (player.onGround()) flags.add(Flag.GROUNDED);
        if (player.isInWater() || player.isInLava()) flags.add(Flag.IN_FLUID);
        if (player.onClimbable()) flags.add(Flag.CLIMBING);
        if (player.isPassenger()) flags.add(Flag.RIDING);
        if (player.getAbilities().flying) flags.add(Flag.FLYING);
        if (player.mayFly()) flags.add(Flag.MAY_FLY);
        if (player.isFallFlying()) flags.add(Flag.GLIDING);
        if (player.isSpectator()) flags.add(Flag.SPECTATOR);
        if (player.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(player)) flags.add(Flag.ELYTRA_EQUIPPED);
        if (EpicFightBridge.isBattleMode(player)) flags.add(Flag.BATTLE_MODE);
        if (EpicFightBridge.isMovementLocked(player)) flags.add(Flag.MOVEMENT_LOCKED);
        if (EpicFightBridge.hasNativeAirJump(player)) flags.add(Flag.NATIVE_AIR_JUMP);
        return new MobilityFacts(flags, EpicFightBridge.stamina(player), EpicFightBridge.costMultiplier(player),
                player.level().getGameTime());
    }

    /**
     * Cheap per-tick check for landing detection: same result as the GROUNDED, IN_FLUID, CLIMBING
     * or RIDING flags of {@link #read}, using vanilla calls only (no Epic Fight lookups).
     */
    public static boolean groundedForTick(Player player) {
        return player.onGround() || player.isInWater() || player.isInLava()
                || player.onClimbable() || player.isPassenger();
    }

    /** Friction of the block that affects the player's movement, read as LivingEntity.travel reads it. */
    public static float groundFriction(Player player) {
        BlockPos pos = player.getBlockPosBelowThatAffectsMyMovement();
        return player.level().getBlockState(pos).getFriction(player.level(), pos, player);
    }

    /**
     * Block speed factor as Entity.getBlockSpeedFactor reads it: the block the player is in, or the
     * block below when that one is 1.0. Before LivingEntity's MOVEMENT_EFFICIENCY blend, which leaves
     * a factor of 1.0 unchanged.
     */
    public static float groundSpeedFactor(Player player) {
        Level level = player.level();
        BlockState in = level.getBlockState(player.blockPosition());
        float factor = in.getBlock().getSpeedFactor();
        if (in.is(Blocks.WATER) || in.is(Blocks.BUBBLE_COLUMN) || factor != 1.0F) {
            return factor;
        }
        return level.getBlockState(player.getBlockPosBelowThatAffectsMyMovement()).getBlock().getSpeedFactor();
    }

    /**
     * Stuck in a slowing block (cobweb, sweet berry bush, powder snow): vanilla will scale this tick's
     * move by Entity.stuckSpeedMultiplier. The field is made public by the access transformer.
     */
    public static boolean stuckInBlock(Player player) {
        return player.stuckSpeedMultiplier.lengthSqr() > 1.0E-7;
    }
}
