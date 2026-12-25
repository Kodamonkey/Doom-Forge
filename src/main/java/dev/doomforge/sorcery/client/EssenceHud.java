package dev.doomforge.sorcery.client;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ClientConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.client.HudRoom;
import dev.doomforge.mobility.core.StaminaBar;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.core.EdgeTuning;
import dev.doomforge.sorcery.core.EssenceBar;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.stamina.Stamina;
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
 * While the Arcane Edge lasts, a bright strip over the bar tells how much of it is left; then the small blade beside it
 * fills up until the spell is ready again. Both bars sit above every vanilla row and the selected item name ({@link EssenceBar#bottomOffset}).
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class EssenceHud {
    private static final ResourceLocation LAYER_ID = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "essence");

    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 5;

    private static final int COLOR_BORDER = 0xFF000000;
    private static final int COLOR_BACKGROUND = 0xFF3A3A3A;
    private static final int COLOR_FILL = 0xFF3DDC84;

    private static final int COLOR_EDGE = 0xFFB4FFD6;
    private static final ResourceLocation BLADE = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "hud/arcane_edge");
    private static final ResourceLocation BLADE_DULL =
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "hud/arcane_edge_dull");
    private static final int BLADE_SIZE = 9;
    /** Pixels between the blade and the bar. */
    private static final int BLADE_GAP = 2;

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
        boolean lit = state.edgeActive();
        if (!lit && !EssenceBar.visible(ClientConfig.showEssenceBar(), essence, max, ClientSorcery.ticksSinceCast())) {
            return;
        }
        boolean staminaVisible = StaminaBar.visible(ClientConfig.showStaminaBar(), Stamina.state(player).amount(),
                Stamina.tuning(player).max());
        int x = graphics.guiWidth() / 2 - BAR_WIDTH / 2;
        int vanillaHeight = Math.max(mc.gui.leftHeight, mc.gui.rightHeight);
        int y = graphics.guiHeight() - EssenceBar.bottomOffset(staminaVisible, vanillaHeight) - BAR_HEIGHT;
        HudRoom.taken(graphics.guiHeight() - y + (lit ? 3 : 2)); // With what the Arcane Edge puts around it.
        int filled = Math.round((BAR_WIDTH - 2) * Math.max(0f, Math.min(1f, essence / max)));
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, COLOR_BORDER);
        graphics.fill(x + 1, y + 1, x + BAR_WIDTH - 1, y + BAR_HEIGHT - 1, COLOR_BACKGROUND);
        if (filled > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + BAR_HEIGHT - 1, COLOR_FILL);
        }
        edge(graphics, state, x, y);
    }

    /** The entry of the Arcane Edge, beside the bar and over it. Nothing when it is neither lit nor coming back. */
    private static void edge(GuiGraphics graphics, SorceryState state, int x, int y) {
        EdgeTuning tuning = ServerConfig.sorcery().edge();
        int cooldown = state.cooldown(Spell.ARCANE_EDGE);
        int bladeX = x - BLADE_GAP - BLADE_SIZE;
        int bladeY = y + (BAR_HEIGHT - BLADE_SIZE) / 2;
        if (state.edgeActive()) {
            int left = Math.max(1, Math.round((float) BAR_WIDTH * state.edgeTicks() / Math.max(1, tuning.durationTicks())));
            int from = x + (BAR_WIDTH - Math.min(BAR_WIDTH, left)) / 2;
            graphics.fill(x, y - 3, x + BAR_WIDTH, y, COLOR_BORDER);
            graphics.fill(from, y - 2, from + Math.min(BAR_WIDTH, left), y - 1, COLOR_EDGE);
            graphics.blitSprite(BLADE, bladeX, bladeY, BLADE_SIZE, BLADE_SIZE);
        } else if (cooldown > 0) {
            graphics.blitSprite(BLADE_DULL, bladeX, bladeY, BLADE_SIZE, BLADE_SIZE);
            int back = Math.round(BLADE_SIZE * (1 - Math.min(1F, (float) cooldown / Math.max(1, tuning.cooldownTicks()))));
            graphics.blitSprite(BLADE, BLADE_SIZE, BLADE_SIZE, 0, BLADE_SIZE - back, bladeX, bladeY + BLADE_SIZE - back,
                    BLADE_SIZE, back);
        }
    }
}
