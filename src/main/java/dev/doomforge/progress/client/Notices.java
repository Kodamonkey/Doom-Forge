package dev.doomforge.progress.client;

import dev.doomforge.DoomForge;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.net.NoticePayload;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Embers, seals and forges won, told one after another in the upper part of the view. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class Notices {
    private static final int LIFE_TICKS = 76;
    private static final int FADE_TICKS = 10;
    private static final Deque<NoticePayload> WAITING = new ArrayDeque<>();
    private static final Ui HUD = new Ui();
    private static int age;

    private Notices() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY,
                ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "progress_notices"), Notices::renderHud);
    }

    static void add(NoticePayload notice) {
        WAITING.add(notice);
    }

    /** They wait while something else covers the view. */
    static void tick(boolean seen) {
        if (seen && !WAITING.isEmpty() && ++age >= LIFE_TICKS) {
            WAITING.remove();
            age = 0;
        }
    }

    /** For the forge's own screen, which already is the place they talk about. */
    static void dropPlaces() {
        NoticePayload first = WAITING.peek();
        WAITING.removeIf(notice -> notice.kind() == NoticePayload.Kind.FORGE || notice.kind() == NoticePayload.Kind.PATH);
        if (first != WAITING.peek()) {
            age = 0;
        }
    }

    static void clear() {
        WAITING.clear();
        age = 0;
    }

    private static void renderHud(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (WAITING.isEmpty() || mc.options.hideGui || mc.screen != null || mc.player == null) {
            return;
        }
        HUD.graphics = graphics;
        HUD.font = mc.font;
        HUD.width = graphics.guiWidth();
        HUD.height = graphics.guiHeight();
        HUD.partial = delta.getGameTimeDeltaPartialTick(false);
        HUD.time = mc.player.tickCount + HUD.partial;
        render(HUD, HUD.height / 6);
    }

    /** The one whose turn it is, with its top at {@code y}. */
    private static void render(Ui ui, int y) {
        NoticePayload notice = WAITING.peek();
        if (notice == null) {
            return;
        }
        float alpha = alpha(ui);
        if (alpha < 0.05F) {
            return;
        }
        int x = ui.width / 2;
        ui.graphics.pose().pushPose();
        ui.graphics.pose().translate(0, 0, 250);
        boolean seals = notice.kind() == NoticePayload.Kind.SEAL;
        int art = seals ? Ui.SEAL + 6 : 14;
        int half = Math.min(x - 4, Math.max(Math.round(ui.font.width(notice.title()) * titleScale(ui, notice)),
                ui.font.width(notice.detail())) / 2 + 46);
        renderBand(ui, x, y, half, art + 38, alpha);
        ui.glow(x, y + art / 2 + 2, 70, 0xFF7A2A, alpha * 0.6F);
        ui.graphics.setColor(1, 1, 1, alpha);
        if (seals) {
            for (Seal seal : Seal.values()) {
                ui.seal(seal, x - Ui.SEAL / 2 + (seal.ordinal() - 1) * (Ui.SEAL + 6), y + 3,
                        ProgressAttachments.of(Minecraft.getInstance().player).state().has(seal));
            }
        } else {
            ui.ember(x - 4, y + 4, true);
        }
        ui.graphics.setColor(1, 1, 1, 1);
        ui.big(notice.title(), x, y + art + 3, titleScale(ui, notice), Ui.withAlpha(Ui.GOLD, alpha));
        ui.centred(notice.detail(), x, y + art + 23, Ui.withAlpha(Ui.BONE, alpha));
        ui.graphics.pose().popPose();
    }

    /** Twice as large if it fits. */
    private static float titleScale(Ui ui, NoticePayload notice) {
        return ui.font.width(notice.title()) * 2 <= ui.width - 40 ? 2 : 1;
    }

    /** A dark band that fades towards its sides, between two threads of hot metal. */
    private static void renderBand(Ui ui, int x, int y, int half, int height, float alpha) {
        Quads q = Quads.begin(ui.graphics);
        int dark = Ui.withAlpha(0xFF0B080C, alpha * 0.8F);
        int hot = Ui.withAlpha(0xFFFF8A2B, alpha * 0.9F);
        int core = half * 3 / 5;
        q.rect(x - core, y, core * 2, height, dark);
        q.fade(x - half, y, half - core, height, 0x000B080C, dark);
        q.fade(x + core, y, half - core, height, dark, 0x000B080C);
        for (int edge : new int[] {y, y + height - 1}) {
            q.fade(x - half, edge, half, 1, 0x00FF8A2B, hot);
            q.fade(x, edge, half, 1, hot, 0x00FF8A2B);
        }
        q.end();
    }

    /** One line, for the forge's own screen: there is something to read under it. */
    static void renderSmall(Ui ui, int y) {
        NoticePayload notice = WAITING.peek();
        float alpha = alpha(ui);
        if (notice == null || alpha < 0.05F) {
            return;
        }
        int x = ui.width / 2;
        ui.graphics.pose().pushPose();
        ui.graphics.pose().translate(0, 0, 250);
        int text = ui.font.width(notice.title());
        renderBand(ui, x, y, Math.min(x - 2, text / 2 + 60), 15, alpha);
        ui.centred(notice.title(), x, y + 4, Ui.withAlpha(Ui.GOLD, alpha));
        ui.graphics.pose().popPose();
    }

    private static float alpha(Ui ui) {
        float t = age + ui.partial;
        return Math.min(1, Math.min(t / FADE_TICKS, (LIFE_TICKS - t) / FADE_TICKS));
    }
}
