package dev.doomforge.mobility.client;

import dev.doomforge.DoomForge;
import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.mobility.core.StaminaBar;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Small stamina bar for outside battle mode, where Epic Fight hides its own (D-013). */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class StaminaHud {
    private static final ResourceLocation LAYER_ID = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "stamina");

    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 5;
    // Vanilla XP bar top is at screenHeight - 29 and the hearts/food row sits at screenHeight - 39,
    // both wider than this bar, so it goes above the armor row (screenHeight - 49) instead.
    // Positioned by arithmetic, not seen in game.
    private static final int BAR_BOTTOM_OFFSET = 55;

    private static final int COLOR_BORDER = 0xFF000000;
    private static final int COLOR_BACKGROUND = 0xFF3A3A3A;
    private static final int COLOR_FILL = 0xFF4FC3F7;

    private StaminaHud() {}

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_BAR, LAYER_ID, StaminaHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (mc.options.hideGui || player == null) {
            return;
        }
        float stamina = EpicFightBridge.stamina(player);
        float max = EpicFightBridge.maxStamina(player);
        if (!StaminaBar.visible(ClientConfig.showStaminaOutsideBattleMode(),
                EpicFightBridge.isBattleMode(player), stamina, max)) {
            return;
        }
        int x = graphics.guiWidth() / 2 - BAR_WIDTH / 2;
        int y = graphics.guiHeight() - BAR_BOTTOM_OFFSET - BAR_HEIGHT;
        int filled = Math.round((BAR_WIDTH - 2) * Math.max(0f, Math.min(1f, stamina / max)));
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, COLOR_BORDER);
        graphics.fill(x + 1, y + 1, x + BAR_WIDTH - 1, y + BAR_HEIGHT - 1, COLOR_BACKGROUND);
        if (filled > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + BAR_HEIGHT - 1, COLOR_FILL);
        }
    }
}
