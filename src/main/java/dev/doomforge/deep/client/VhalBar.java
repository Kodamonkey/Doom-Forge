package dev.doomforge.deep.client;

import dev.doomforge.DoomForge;
import dev.doomforge.deep.Vhal;
import dev.doomforge.deep.core.VhalPhase;
import dev.doomforge.deep.core.VhalStages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/** His health as a bar of hot metal in an iron mould, with a notch where he changes, and his posture under it. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class VhalBar {
    private static final ResourceLocation ART = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/gui/vhal_bar.png");
    static final int WIDTH = 214;
    private static final int HEIGHT = 15;
    /** Inside of the mould. */
    private static final int LEFT = 7;
    private static final int INNER = 200;
    private static final int BAR_TOP = 4;
    private static final int BAR = 7;
    private static final int POSTURE = 120;

    /** What he has just lost is seen for a moment. */
    private static float behind = 1;
    private static long at;

    private VhalBar() {
    }

    @SubscribeEvent
    public static void onBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        Vhal vhal = DeepClient.current();
        if (vhal == null || !event.getBossEvent().getName().getString().equals(vhal.getDisplayName().getString())) {
            return;
        }
        event.setCanceled(true);
        event.setIncrement(HEIGHT + 26);
        draw(event.getGuiGraphics(), vhal, event.getBossEvent().getProgress(), event.getBossEvent().getName(), event.getY());
    }

    private static void draw(GuiGraphics graphics, Vhal vhal, float health, Component name, int top) {
        Font font = Minecraft.getInstance().font;
        long now = System.currentTimeMillis();
        float passed = Math.min(100, now - at) / 1000F;
        at = now;
        behind = health >= behind ? health : Math.max(health, behind - passed * 0.12F);
        int middle = graphics.guiWidth() / 2;
        int x = middle - WIDTH / 2;
        graphics.drawString(font, name, middle - font.width(name) / 2, top - 8, 0xFFF2DCC0);
        int y = top + 2;
        graphics.blit(ART, x, y, 0, 0, WIDTH, HEIGHT, 256, 64);
        int lost = Mth.ceil(INNER * behind);
        int left = health > 0 ? Math.max(1, Math.round(INNER * health)) : 0;
        graphics.fill(x + LEFT, y + BAR_TOP, x + LEFT + lost, y + BAR_TOP + BAR, 0xFF7E7A86);
        graphics.blit(ART, x + LEFT, y + BAR_TOP, 0, 16 + 8 * vhal.phase().ordinal(), left, BAR, 256, 64);
        notch(graphics, x, y, VhalPhase.HAMMER.until(), health);
        notch(graphics, x, y, VhalPhase.LIT_FORGE.until(), health);
        notch(graphics, x, y, VhalStages.JUDGEMENT, health);
        posture(graphics, middle, y + HEIGHT + 1, vhal.posture());
    }

    private static void notch(GuiGraphics graphics, int x, int y, double share, float health) {
        int at = x + LEFT + (int) Math.round(INNER * share);
        graphics.fill(at - 1, y + BAR_TOP - 2, at + 2, y + BAR_TOP + BAR + 2, 0xFF0D0C10);
        graphics.fill(at, y + BAR_TOP - 1, at + 1, y + BAR_TOP + BAR + 1, health > share ? 0xFFFFE9B0 : 0xFF6D6F7C);
    }

    /** It narrows from both sides: when nothing is left, he breaks. */
    private static void posture(GuiGraphics graphics, int middle, int y, float share) {
        if (share > 0.995F) {
            return;
        }
        int half = Math.round(POSTURE / 2F * share);
        graphics.fill(middle - POSTURE / 2 - 1, y, middle + POSTURE / 2 + 1, y + 4, 0xC00D0C10);
        graphics.fill(middle - half, y + 1, middle + half, y + 3, share < 0.3F ? 0xFFFFF0C0 : 0xFFE0A050);
    }
}
