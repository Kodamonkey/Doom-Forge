package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.Stance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * With the new core: how every player in sight waits with a sword in the hand. On guard with a rival near or after a strike,
 * and else with the point down. Each client sees to it by itself, and no rule looks at it.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class RestLook {
    /** Blocks to a rival, and a little more before it is forgotten. */
    private static final double NEAR = 10;
    private static final double STILL_NEAR = 12;
    /** Ticks after a strike. */
    private static final int FOUGHT = 100;
    /** Ticks between two looks around. */
    private static final int LOOKS = 10;

    private RestLook() {
    }

    /** Before the mix of each body takes its tick. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused() || !ServerConfig.newCore()) {
            return;
        }
        for (AbstractClientPlayer player : mc.level.players()) {
            PlayerAnimations.rest(player, rest(player));
        }
    }

    private static String rest(AbstractClientPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!CombatWeapons.isComboWeapon(held) || CombatWeapons.kind(held) != WeaponKind.NORMAL || !isIdle(player)) {
            return null;
        }
        LayeredBody body = PlayerAnimations.body(player.getId());
        boolean ready = body != null && body.rest().filter(CombatClips.READY::equals).isPresent();
        if (body != null && body.sinceStrike(AnimClock.ticks()) < FOUGHT) {
            return CombatClips.READY;
        }
        if (body != null && body.rest().isPresent() && (player.tickCount + player.getId()) % LOOKS != 0) {
            return ready ? CombatClips.READY : CombatClips.REST;
        }
        return hasRival(player, ready ? STILL_NEAR : NEAR) ? CombatClips.READY : CombatClips.REST;
    }

    /** Minecraft has nothing of its own to show with that body. */
    private static boolean isIdle(AbstractClientPlayer player) {
        return player.isAlive() && !player.isCrouching() && !player.isUsingItem() && !player.swinging
                && !BodyMotion.bearing(player).carried() && !player.isVisuallySwimming()
                && !player.getAbilities().flying && MobilityAttachments.stance(player) == Stance.NONE;
    }

    private static boolean hasRival(AbstractClientPlayer player, double near) {
        return !player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(near),
                e -> e instanceof Enemy && e.isAlive() && !e.isInvisible() && e.distanceTo(player) <= near && player.hasLineOfSight(e)).isEmpty();
    }
}
