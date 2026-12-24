package dev.doomforge.sorcery.client;

import dev.doomforge.DoomForge;
import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.mobility.core.StaminaBar;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.core.EssenceBar;
import dev.doomforge.sorcery.core.SorceryState;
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

/**
 * Green arcane essence bar: centered, above the stamina bar when that one shows, in its place otherwise.
 * Both bars sit above every vanilla row and the selected item name ({@link EssenceBar#bottomOffset}).
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class EssenceHud {
    private static final ResourceLocation LAYER_ID = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "essence");

    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 5;

    private static final int COLOR_BORDER = 0xFF000000;
    private static final int COLOR_BACKGROUND = 0xFF3A3A3A;
    private static final int COLOR_FILL = 0xFF3DDC84;

    private EssenceHud() {}

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        // After health, armor, food, vehicle health and air: by then the GUI's left and right heights
        // say how far up the vanilla rows reach this frame.
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, LAYER_ID, EssenceHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (mc.options.hideGui || player == null) {
            return;
        }
        // Re-read every frame: each sync replaces the attachment object.
        SorceryState state = SorceryAttachments.state(player);
        float essence = state.essence();
        float max = SorceryStats.tuning(player).maxEssence();
        if (!EssenceBar.visible(ClientConfig.showEssenceBar(), essence, max, ClientSorcery.ticksSinceCast())) {
            return;
        }
        boolean staminaVisible = StaminaBar.visible(ClientConfig.showStaminaOutsideBattleMode(),
                EpicFightBridge.isBattleMode(player), EpicFightBridge.stamina(player),
                EpicFightBridge.maxStamina(player));
        int x = graphics.guiWidth() / 2 - BAR_WIDTH / 2;
        int vanillaHeight = Math.max(mc.gui.leftHeight, mc.gui.rightHeight);
        int y = graphics.guiHeight() - EssenceBar.bottomOffset(staminaVisible, vanillaHeight) - BAR_HEIGHT;
        int filled = Math.round((BAR_WIDTH - 2) * Math.max(0f, Math.min(1f, essence / max)));
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, COLOR_BORDER);
        graphics.fill(x + 1, y + 1, x + BAR_WIDTH - 1, y + BAR_HEIGHT - 1, COLOR_BACKGROUND);
        if (filled > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + BAR_HEIGHT - 1, COLOR_FILL);
        }
    }
}
