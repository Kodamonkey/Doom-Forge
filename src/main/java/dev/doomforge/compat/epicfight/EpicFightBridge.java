package dev.doomforge.compat.epicfight;

import java.util.function.BiPredicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;

/**
 * The single place that talks to Epic Fight from common (client and server) code.
 * Must not reference any client class: a dedicated server has to start.
 * Every method falls back to a neutral default when the player has no Epic Fight patch.
 */
public final class EpicFightBridge {
    private EpicFightBridge() {
    }

    private static PlayerPatch<?> patch(Player player) {
        return EpicFightCapabilities.getPlayerPatch(player);
    }

    /** Current stamina, or 0 if the player has no patch. */
    public static float stamina(Player player) {
        PlayerPatch<?> patch = patch(player);
        return patch == null ? 0.0F : patch.getStamina();
    }

    /** Maximum stamina, or 0 if the player has no patch. */
    public static float maxStamina(Player player) {
        PlayerPatch<?> patch = patch(player);
        return patch == null ? 0.0F : patch.getMaxStamina();
    }

    /** Armor-weight stamina multiplier, or 1 if the player has no patch. */
    public static float costMultiplier(Player player) {
        PlayerPatch<?> patch = patch(player);
        return patch == null ? 1.0F : patch.getModifiedStaminaConsume(1.0F);
    }

    /**
     * Spends stamina the way Epic Fight does (delay regeneration, then subtract).
     * Compared by hand so that "stamina equal to the cost" is accepted, like in the core.
     */
    public static boolean consumeStamina(ServerPlayer player, float amount) {
        PlayerPatch<?> patch = patch(player);
        if (patch == null || patch.getStamina() < amount) {
            return false;
        }
        patch.resetActionTick();
        patch.setStamina(patch.getStamina() - amount);
        return true;
    }

    public static boolean isBattleMode(Player player) {
        PlayerPatch<?> patch = patch(player);
        return patch != null && patch.isEpicFightMode();
    }

    public static boolean isMovementLocked(Player player) {
        PlayerPatch<?> patch = patch(player);
        return patch != null && patch.getEntityState().movementLocked();
    }

    /** True when Epic Fight's own Phantom Ascent double jump is active (equipped and in battle mode). */
    public static boolean hasNativeAirJump(Player player) {
        PlayerPatch<?> patch = patch(player);
        if (patch == null || !patch.isEpicFightMode()) {
            return false;
        }
        SkillContainer mover = patch.getSkill(SkillSlots.MOVER);
        return mover != null && mover.hasSkill(EpicFightSkills.PHANTOM_ASCENT.get());
    }

    /** True when the damage type carries Epic Fight's {@code epicfight:bypass_dodge} tag. */
    public static boolean bypassesDodge(DamageSource source) {
        return source.is(EpicFightDamageTypeTags.BYPASS_DODGE);
    }

    /**
     * True when the damage type carries Epic Fight's {@code epicfight:unblockable} tag (constant spelled
     * {@code UNBLOCKALBE} in Epic Fight) or {@code epicfight:guard_puncture}: damage its guard cannot stop.
     */
    public static boolean isUnblockable(DamageSource source) {
        return source.is(EpicFightDamageTypeTags.UNBLOCKALBE) || source.is(EpicFightDamageTypeTags.GUARD_PUNCTURE);
    }

    /**
     * The dash's i-frames: {@link #registerIncomingFilter} as {@code "doomforge:dash_iframes"}, priority 2,
     * which runs before Epic Fight's guard (priority 1).
     */
    public static void registerDodgeWindow(BiPredicate<ServerPlayer, DamageSource> blocks) {
        registerIncomingFilter("doomforge:dash_iframes", 2, blocks);
    }

    /**
     * Cancels incoming damage to a server player when {@code blocks} says so. A higher priority runs
     * first (Epic Fight's guard is 1), and once one filter cancels, the later ones are skipped.
     * Cancelling here makes the attacker register a miss. This hook receives all damage, so the
     * predicate must filter by source itself.
     */
    public static void registerIncomingFilter(String id, int priority, BiPredicate<ServerPlayer, DamageSource> blocks) {
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(event -> {
            if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player
                    && blocks.test(player, event.getDamageSource())) {
                event.cancel();
            }
        }, id, priority);
    }
}
