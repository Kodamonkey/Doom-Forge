package dev.doomforge.story.client;

import dev.doomforge.DoomForge;
import dev.doomforge.grave.client.MapHud;
import dev.doomforge.mobility.client.HudRoom;
import dev.doomforge.story.net.LinePayload;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** What somebody is saying, over the hotbar: their name and two rows of words. Nothing stops for it. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class StoryLines {
    private static final int FADE_TICKS = 5;
    /** Sixty letters in two rows, with room to spare. */
    private static final int WIDTH = 250;
    private static final int ROW = 10;
    private static final int PAD = 4;
    /** Over the message that Minecraft writes above everything else at the bottom, and under it when there is no bar. */
    private static final int OVER_BARS = 4;
    private static final int LEAST = 72;
    /** Over the place where chat is written. */
    private static final int OVER_SCREEN = 18;
    private static final int GOLD = 0xFFE3A0;
    private static final int BONE = 0xF2E8D8;
    private static final int DARK = 0x0B080C;

    @Nullable
    private static LinePayload line;
    private static int age;
    /** Pixels from the bottom. It may go up while a line is said, but never comes down. */
    private static int bottom;

    private StoryLines() {
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onLine(LinePayload now) {
        if (now.ticks() <= 0) {
            if (line != null) {
                age = Math.max(age, line.ticks() - FADE_TICKS); // It fades, as if it had been read.
            }
            return;
        }
        line = now;
        age = 0;
        bottom = 0;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1F, 0.5F));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.screen instanceof DeathScreen) {
            line = null;
        }
        if (line != null && !mc.isPaused() && ++age >= line.ticks()) {
            line = null;
        }
    }

    /** The server knows what a click on whoever speaks is for; here it only must not eat nor raise a shield as well. */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide && line != null && event.getTarget().getId() == line.speaker()) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** What is being said, or nothing: not what only fades. */
    @Nullable
    public static LinePayload shown() {
        return line == null || age >= line.ticks() - FADE_TICKS ? null : line;
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "story_lines"),
                StoryLines::renderHud);
    }

    private static void renderHud(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (line == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        bottom = Math.max(bottom, Math.max(LEAST, HudRoom.reached() + OVER_BARS));
        render(graphics, mc.font, line, bottom, delta.getGameTimeDeltaPartialTick(false));
    }

    /** Somebody may speak while the player looks at the forge. */
    @SubscribeEvent
    public static void onScreen(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (line != null && mc.level != null && !mc.isPaused()) {
            render(event.getGuiGraphics(), mc.font, line, OVER_SCREEN, mc.getTimer().getGameTimeDeltaPartialTick(false));
        }
    }

    /** The name and the words, in as many rows as they need: two, if the words are no longer than they may be. */
    private static List<FormattedCharSequence> rows(Font font, LinePayload said, int width) {
        Component all = Component.empty().append(said.name().copy().withColor(GOLD)).append("  ").append(said.words());
        return font.split(all, width);
    }

    private static void render(GuiGraphics graphics, Font font, LinePayload said, int bottom, float partial) {
        float t = age + partial;
        float alpha = Mth.clamp(Math.min(t, said.ticks() - t) / FADE_TICKS, 0, 1);
        if (alpha < 0.05F) {
            return;
        }
        int low = graphics.guiHeight() - bottom;
        // From the middle to each side: the map may be at the bottom too.
        int half = (int) MapHud.besides(graphics, partial, low - 2 * ROW - 2 * PAD, low) - 2 * PAD;
        List<FormattedCharSequence> rows = rows(font, said, Math.max(80, Math.min(WIDTH, half * 2)));
        int widest = rows.stream().mapToInt(font::width).max().orElse(0);
        int x = graphics.guiWidth() / 2;
        int top = low - rows.size() * ROW - 2 * PAD + 2;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        graphics.fill(x - widest / 2 - 2 * PAD, top, x + widest / 2 + 2 * PAD, low, Math.round(alpha * 150) << 24 | DARK);
        for (int i = 0; i < rows.size(); i++) {
            graphics.drawString(font, rows.get(i), x - font.width(rows.get(i)) / 2, top + PAD + i * ROW,
                    Math.max(8, Math.round(alpha * 255)) << 24 | BONE);
        }
        graphics.pose().popPose();
    }
}
