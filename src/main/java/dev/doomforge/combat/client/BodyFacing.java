package dev.doomforge.combat.client;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.config.ServerConfig;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** With a combo weapon in hand the body faces the crosshair, even when walking sideways or backwards. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class BodyFacing {
    private BodyFacing() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() && ServerConfig.combat().enabled()
                && CombatWeapons.isComboWeapon(player.getMainHandItem()) && player.isAlive()
                && !player.isPassenger() && !player.isFallFlying() && !player.isVisuallySwimming()
                && !player.isSleeping()) {
            player.yBodyRot = player.getYHeadRot();
        }
    }
}
