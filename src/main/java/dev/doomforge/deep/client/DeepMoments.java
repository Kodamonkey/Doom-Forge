package dev.doomforge.deep.client;

import dev.doomforge.DoomForge;
import dev.doomforge.deep.Hall;
import dev.doomforge.deep.net.MomentPayload;
import dev.doomforge.grave.client.MapHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** His name when he wakes, the ground that shakes, the last sentence and the gold that comes with it. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class DeepMoments {
    private static final int NAME_TICKS = 56;
    private static final int WORDS_TICKS = 170;
    private static final int GOLD_OVER = 50;
    private static final float DEGREES = 1.5F;

    private static MomentPayload.Kind shown;
    private static Component text = Component.empty();
    private static int age;
    private static boolean golden;
    private static int gold;
    private static float shake;
    private static float shakeBefore;

    private DeepMoments() {
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onMoment(MomentPayload moment) {
        if (moment.kind() == null) {
            return;
        }
        if (moment.kind() == MomentPayload.Kind.SHAKE) {
            shake = Math.max(shake, Mth.clamp(moment.strength(), 0, 1));
            return;
        }
        shown = moment.kind();
        text = moment.text();
        age = 0;
        golden |= moment.kind() == MomentPayload.Kind.WORDS;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            shown = null;
            shake = shakeBefore = 0;
        }
        if (mc.level == null || !Hall.is(mc.level) || DeepClient.current() != null) {
            golden = false;
            gold = 0;
        }
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        shakeBefore = shake;
        shake = shake < 0.02F ? 0 : shake * 0.78F;
        gold = Math.min(GOLD_OVER, gold + (golden ? 1 : 0));
        if (mc.screen instanceof DeathScreen) {
            shown = null;
        }
        // The last sentence is said once: it waits for whoever has something else open.
        boolean waits = shown == MomentPayload.Kind.WORDS && mc.screen != null;
        if (shown != null && !waits && ++age > length()) {
            shown = null;
        }
    }

    /** From the dark red of a dead forge, 0, to the gold of one that burns. */
    static float gold(float partialTick) {
        return Mth.clamp((gold + (golden && gold < GOLD_OVER ? partialTick : 0)) / GOLD_OVER, 0, 1);
    }

    /** Nobody who has asked the game for less movement gets more of it. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick();
        float now = Mth.lerp(partial, shakeBefore, shake) * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (now <= 0 || Minecraft.getInstance().player == null) {
            return;
        }
        float t = Minecraft.getInstance().player.tickCount + partial;
        event.setPitch(event.getPitch() + Mth.sin(t * 2.9F) * now * DEGREES);
        event.setRoll(event.getRoll() + Mth.cos(t * 2.3F) * now * DEGREES);
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "deep_moments"),
                DeepMoments::render);
    }

    /** The sentence at the end of the last fight is on the screen. */
    public static boolean saying() {
        return shown == MomentPayload.Kind.WORDS;
    }

    private static int length() {
        return shown == MomentPayload.Kind.WORDS ? WORDS_TICKS : NAME_TICKS;
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (shown == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        float t = age + delta.getGameTimeDeltaPartialTick(false);
        boolean words = shown == MomentPayload.Kind.WORDS;
        float alpha = Mth.clamp(Math.min(t / (words ? 24F : 10F), (length() - t) / 20F), 0, 1);
        if (alpha < 0.05F) {
            return;
        }
        int x = graphics.guiWidth() / 2;
        int y = words ? graphics.guiHeight() / 3 : graphics.guiHeight() * 2 / 3 - 16;
        if (words) {
            // The world draws back while it is said.
            int dark = Math.round(alpha * 120) << 24;
            graphics.fillGradient(0, 0, graphics.guiWidth(), graphics.guiHeight() / 3, dark, dark / 2 & 0xFF000000);
            graphics.fillGradient(0, graphics.guiHeight() / 3, graphics.guiWidth(), graphics.guiHeight(), dark / 2 & 0xFF000000, 0);
        }
        Font font = mc.font;
        // From the middle to each side: the last words do not run into the map.
        int room = graphics.guiWidth() / 2 - 20;
        if (words) {
            room = Math.max(60, Math.min(room, (int) MapHud.besides(graphics, delta.getGameTimeDeltaPartialTick(false), y - 9, y + 60) - 4));
        }
        float scale = !words ? 2.4F : font.width(text) * 1.6F <= room * 4 && room >= 150 ? 1.6F : 1.25F;
        int colour = Math.max(8, Math.round(alpha * 255)) << 24 | (words ? 0xFFE3A0 : 0xF2DCC0);
        float opened = 1 - (1 - Mth.clamp(t / 18, 0, 1)) * (1 - Mth.clamp(t / 18, 0, 1));
        int widest = 0;
        var lines = font.split(text, Math.round(room * 2 / scale));
        for (int i = 0; i < lines.size(); i++) {
            int width = font.width(lines.get(i));
            widest = Math.max(widest, Math.round(width * scale));
            graphics.pose().pushPose();
            graphics.pose().translate(x, y + i * (font.lineHeight + 2) * scale, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.drawString(font, lines.get(i), -width / 2, 0, colour);
            graphics.pose().popPose();
        }
        int half = Math.round(Math.min(room, widest / 2F + 24) * opened);
        int under = y + Math.round(lines.size() * (font.lineHeight + 2) * scale) + 3;
        int hot = Math.round(alpha * 230) << 24 | 0xFF8A2B;
        thread(graphics, x, under, half, hot);
        if (words) {
            thread(graphics, x, y - 9, half, hot);
        }
    }

    /** A line of hot metal that fades towards its ends. */
    private static void thread(GuiGraphics graphics, int x, int y, int half, int colour) {
        int steps = 12;
        for (int i = 0; i < steps; i++) {
            int a = Math.round((colour >>> 24) * (1 - i / (float) steps));
            int from = half * i / steps;
            int to = half * (i + 1) / steps;
            int c = a << 24 | colour & 0xFFFFFF;
            graphics.fill(x + from, y, x + to, y + 1, c);
            graphics.fill(x - to, y, x - from, y + 1, c);
        }
    }
}
