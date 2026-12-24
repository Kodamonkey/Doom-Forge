package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Ticks this client has played, for the combo and the animations. The world's game time will not do:
 * the server overwrites it every second, so it jumps back whenever the server runs slow.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class AnimClock {
    private static long ticks;

    private AnimClock() {
    }

    public static long ticks() {
        return ticks;
    }

    /** First of all, so that everything in the same tick reads the same time. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && !mc.isPaused()) {
            ticks++;
        }
    }
}
