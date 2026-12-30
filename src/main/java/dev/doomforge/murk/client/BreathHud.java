package dev.doomforge.murk.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.doomforge.DoomForge;
import dev.doomforge.mobility.client.HudRoom;
import dev.doomforge.mobility.core.StaminaBar;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.MurkBreath;
import dev.doomforge.murk.core.BreathState;
import dev.doomforge.murk.core.BreathTuning;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The breath that is left, as a strip of ash with an ember at its end that eats it. Only in the fog, while it is held and
 * while it comes back, above the bars of stamina and essence.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class BreathHud {
    private static final ResourceLocation LAYER_ID = id("murk_breath");
    private static final ResourceLocation FRAME = id("murk/breath_frame");
    private static final ResourceLocation ASH = id("murk/breath_ash");
    private static final ResourceLocation EMBER = id("murk/breath_ember");
    private static final int WIDTH = 91;
    private static final int HEIGHT = 9;
    /** The strip inside the frame. */
    private static final int LEFT = 9;
    private static final int LENGTH = 79;
    private static final int ASH_TOP = 2;
    private static final int ASH_HEIGHT = 5;
    private static final int EMBER_WIDTH = 5;
    /** Under this share it flickers. */
    private static final float LOW = 0.2F;
    private static final int ABOVE_OTHERS = 16;

    private BreathHud() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, path);
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.AIR_LEVEL, LAYER_ID, BreathHud::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (mc.options.hideGui || player == null || player.isSpectator()
                || player.isCreative() && !Gifts.has(player, Gift.BREATH)) {
            return;
        }
        BreathTuning tuning = Murk.breath(player.level());
        BreathState breath = MurkAttachments.breath(player);
        boolean losing = MurkBreath.isLosing(player);
        boolean goes = losing || breath.holding();
        if (!goes && breath.isFull(tuning)) {
            return;
        }
        float share = Mth.clamp(breath.left() / tuning.maxTicks(), 0, 1);
        int x = (graphics.guiWidth() - WIDTH) / 2;
        int y = graphics.guiHeight() - bottom(mc) - HEIGHT;
        HudRoom.taken(graphics.guiHeight() - y);
        RenderSystem.enableBlend();
        graphics.blitSprite(FRAME, x, y, WIDTH, HEIGHT);
        int filled = Math.round(LENGTH * share);
        if (filled > 0) {
            graphics.blitSprite(ASH, LENGTH, ASH_HEIGHT, 0, 0, x + LEFT, y + ASH_TOP, filled, ASH_HEIGHT);
        }
        if (goes && filled > 0) {
            float time = player.tickCount + delta.getGameTimeDeltaPartialTick(false);
            float speed = share < LOW ? 0.9F : 0.25F;
            graphics.setColor(1, 1, 1, 0.75F + 0.25F * Mth.sin(time * speed));
            graphics.blitSprite(EMBER, Math.max(x + LEFT, x + LEFT + filled - EMBER_WIDTH), y + ASH_TOP - 1, EMBER_WIDTH,
                    ASH_HEIGHT + 2);
            graphics.setColor(1, 1, 1, 1);
        }
        if (ClientBreath.refused() || goes && filled == 0 && player.tickCount / 5 % 2 == 0) {
            graphics.setColor(1, 0.35F, 0.25F, 0.8F);
            graphics.blitSprite(FRAME, x, y, WIDTH, HEIGHT);
            graphics.setColor(1, 1, 1, 1);
        }
        RenderSystem.disableBlend();
    }

    /**
     * Pixels up from the bottom of the screen to the bar. Clear of the bars of stamina and essence and of the
     * line of text the game writes there, whether they show or not: it does not jump when one appears.
     */
    private static int bottom(Minecraft mc) {
        return StaminaBar.bottomOffset(Math.max(mc.gui.leftHeight, mc.gui.rightHeight)) + ABOVE_OTHERS;
    }
}
