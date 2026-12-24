package dev.doomforge.compat.epicfight.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;

/** While DoomForge's own combat is on, players keep Minecraft's model and camera instead of Epic Fight's. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class EpicFightClientSilencer {
    /** Epic Fight runs higher priorities first, so this one has the last word. */
    private static final int LAST = -10;

    private EpicFightClientSilencer() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            EpicFightClientEventHooks.Render.VALIDATE_PLAYER_MODEL_TO_RENDER.registerEvent(e -> {
                if (ServerConfig.combat().enabled()) {
                    e.setShouldRender(false);
                }
            }, "doomforge:combat_model", LAST);
            EpicFightClientEventHooks.Camera.ACTIVATE_TPS_CAMERA.registerEvent(e -> {
                if (ServerConfig.combat().enabled()) {
                    e.cancel();
                }
            }, "doomforge:combat_camera", 0);
        });
    }
}
