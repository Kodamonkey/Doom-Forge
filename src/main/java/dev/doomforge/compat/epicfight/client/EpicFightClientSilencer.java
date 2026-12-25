package dev.doomforge.compat.epicfight.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.client.SorceryKeys;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.client.events.engine.RenderEngine;
import yesman.epicfight.client.input.EpicFightKeyMappings;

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

    /**
     * Takes the mode key before Epic Fight reads it, at the start of handleKeybinds. Cancelling the mode
     * change alone is too late: by then its battle HUD is already on screen, and nothing hides it again.
     */
    @SubscribeEvent
    public static void onClientTickPre(ClientTickEvent.Pre event) {
        if (ServerConfig.combat().enabled()) {
            while (EpicFightKeyMappings.SWITCH_MODE.consumeClick()) {
                // Dropped on purpose.
            }
            // It starts out visible in every world, battle mode or not. Does nothing once hidden.
            RenderEngine.getInstance().battleModeHUD.slideDown();
        }
        // Both use Y by default, and a screen gives the spell up. Whoever rebinds either key gets the wheel back.
        if (ServerConfig.sorcery().enabled() && SorceryKeys.CONVERGENCE.same(EpicFightKeyMappings.OPEN_EMOTE_WHEEL)) {
            while (EpicFightKeyMappings.OPEN_EMOTE_WHEEL.consumeClick()) {
                // Dropped on purpose.
            }
        }
    }
}
