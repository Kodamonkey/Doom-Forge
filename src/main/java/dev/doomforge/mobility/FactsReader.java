package dev.doomforge.mobility;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.core.Flag;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.stamina.Stamina;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Reads the facts the mobility rules need from a player. Common code: runs on both sides. */
public final class FactsReader {
    /** Moves that have to be learned. */
    private static final Set<Ability> LEARNED =
            EnumSet.of(Ability.DOUBLE_JUMP, Ability.AIR_DASH, Ability.WALL_JUMP, Ability.ASH_GLIDE, Ability.PLUNGE);
    /** The playtest puts its own answer here for a while; nothing else changes it. */
    public static volatile BiPredicate<Player, Ability> knows = Abilities::has;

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
        if (CombatAttachments.data(player).striking() || player.swinging) flags.add(Flag.STRIKING);
        if (LooseBody.works(player)) flags.add(Flag.LOOSE_BODY);
        MobilityState state = MobilityAttachments.state(player);
        // The server may see the client's request a little before its own count is over.
        int slack = player.level().isClientSide() ? 0 : ServerConfig.tuning().serverTimingSlack();
        if (state.plunging() || state.recovering(player.level().getGameTime() + slack)) flags.add(Flag.MOVEMENT_LOCKED);
        Set<Ability> known = EnumSet.noneOf(Ability.class);
        for (Ability ability : LEARNED) {
            if (knows.test(player, ability)) known.add(ability);
        }
        // The request may have come late: what the client already had by then counts too.
        float stamina = Stamina.state(player).amount() + (player.level().isClientSide() ? 0.0F : Stamina.late());
        return new MobilityFacts(flags, stamina, player.level().getGameTime(), known, null);
    }

    /**
     * Cheap per-tick check for landing detection: same result as the GROUNDED, IN_FLUID, CLIMBING
     * or RIDING flags of {@link #read}, without reading the rest.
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
