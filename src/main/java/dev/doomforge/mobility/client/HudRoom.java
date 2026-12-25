package dev.doomforge.mobility.client;

import dev.doomforge.DoomForge;
import dev.doomforge.mobility.core.StaminaBar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Keeps the line of text that the game writes over the hotbar out of our bars. Minecraft puts it above its own rows,
 * whose height is public: while the line is drawn, that height also counts whatever we have drawn this frame.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class HudRoom {
    /** Pixels from the bottom of the screen to the top of the highest of our bars in this frame, or 0. */
    private static int top;
    private static int vanillaHeight;
    private static int reached;

    private HudRoom() {
    }

    /** Whoever draws over the hotbar says how far up it reaches, on every frame in which it shows. */
    public static void taken(int pixelsFromBottom) {
        top = Math.max(top, pixelsFromBottom);
    }

    /** Pixels from the bottom of the screen to the top of the highest row or bar, theirs or ours, in the last frame. */
    public static int reached() {
        return reached;
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.OVERLAY_MESSAGE, id("message_room"), (graphics, delta) -> {
            Gui gui = Minecraft.getInstance().gui;
            vanillaHeight = gui.leftHeight;
            gui.leftHeight = StaminaBar.heightForMessage(gui.leftHeight, top);
            reached = Math.max(top, Math.max(vanillaHeight, gui.rightHeight));
            top = 0;
        });
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, id("message_room_end"),
                (graphics, delta) -> Minecraft.getInstance().gui.leftHeight = vanillaHeight);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, path);
    }
}
