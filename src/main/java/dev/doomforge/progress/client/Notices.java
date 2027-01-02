package dev.doomforge.progress.client;

import dev.doomforge.DoomForge;
import dev.doomforge.deep.FloorMark;
import dev.doomforge.deep.Hall;
import dev.doomforge.deep.client.DeepMoments;
import dev.doomforge.grave.client.MapHud;
import dev.doomforge.lesson.LessonView;
import dev.doomforge.progress.ProgressAttachments;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.progress.net.NoticePayload;
import dev.doomforge.rival.Rival;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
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
    /** Advice takes longer to read than news, and waits until there are none. */
    private static final int HINT_TICKS = 170;
    private static final int HINT_WIDTH = 230;
    /** Between the words and the end of the band, at least. */
    private static final int AIR = 4;
    /** Height of the one of the forge's screen. */
    static final int SMALL = 15;
    /** The age of what nobody has seen yet: it is not drawn until a tick has let it begin. */
    private static final int UNSEEN = -1;
    private static final Deque<NoticePayload> WAITING = new ArrayDeque<>();
    private static final Deque<NoticePayload> HINTS = new ArrayDeque<>();
    private static final Ui HUD = new Ui();
    private static int age = UNSEEN;
    private static int hintAge = UNSEEN;

    private Notices() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.BOSS_OVERLAY,
                ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "progress_notices"), Notices::renderHud);
    }

    static void add(NoticePayload notice) {
        (notice.kind() == NoticePayload.Kind.HINT ? HINTS : WAITING).add(notice);
    }

    /** They wait while something else covers the view. The forge's screen shows the news, but not the advice. */
    static void tick(boolean clear, boolean atForge) {
        if ((clear || atForge) && !WAITING.isEmpty()) {
            hintAge = UNSEEN; // Whatever was being read begins again after this.
            if (clear && bossFalls(Minecraft.getInstance().level)) {
                age = UNSEEN;
            } else if (++age >= LIFE_TICKS) {
                WAITING.remove();
                age = UNSEEN;
            }
        } else if (clear && !HINTS.isEmpty() && ++hintAge >= HINT_TICKS) {
            HINTS.remove();
            hintAge = UNSEEN;
        }
    }

    /**
     * What was won is told once the fall is over: the band would cover whoever falls. That of the last smith ends when the way
     * back is open and the last words have been said.
     */
    private static boolean bossFalls(ClientLevel level) {
        boolean shut = Hall.is(level);
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Rival rival && rival.isDeadOrDying()) {
                return true;
            }
            shut &= !(entity instanceof FloorMark mark && mark.kind() == FloorMark.Kind.LIGHT);
        }
        return shut || DeepMoments.saying();
    }

    /** For the forge's own screen, which already is the place they talk about. */
    static void dropPlaces() {
        NoticePayload first = WAITING.peek();
        WAITING.removeIf(notice -> notice.kind() == NoticePayload.Kind.FORGE || notice.kind() == NoticePayload.Kind.PATH);
        if (first != WAITING.peek()) {
            age = UNSEEN;
        }
    }

    static void clear() {
        WAITING.clear();
        HINTS.clear();
        age = UNSEEN;
        hintAge = UNSEEN;
    }

    private static void renderHud(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (WAITING.isEmpty() && HINTS.isEmpty() || mc.options.hideGui || mc.screen != null || mc.player == null
                || LessonView.of(mc.player).isPresent()) {
            return;
        }
        HUD.graphics = graphics;
        HUD.font = mc.font;
        HUD.width = graphics.guiWidth();
        HUD.height = graphics.guiHeight();
        HUD.partial = delta.getGameTimeDeltaPartialTick(false);
        HUD.time = mc.player.tickCount + HUD.partial;
        if (WAITING.isEmpty()) {
            renderHint(HUD, HUD.height / 6);
        } else {
            render(HUD, HUD.height / 6);
        }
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
        // As if it were as tall as it can be: the map must not make it jump.
        int room = Math.min(x - 4, (int) MapHud.besides(ui.graphics, ui.partial, y, y + art + 58)) - AIR;
        int words = ui.font.width(notice.title());
        float scale = words <= room ? 2 : words * 1.5F <= room * 2 ? 1.5F : 1;
        List<FormattedCharSequence> title = ui.font.split(notice.title(), (int) (room * 2 / scale));
        List<FormattedCharSequence> detail = ui.font.split(notice.detail(), room * 2);
        int text = Math.max(Math.round(widest(ui, title) * scale), widest(ui, detail)) / 2;
        int half = Math.min(room + AIR, text + 46);
        int under = art + 23 + (title.size() - 1) * Ui.LINE;
        renderBand(ui, x, y, half, text, under + 5 + detail.size() * Ui.LINE, alpha);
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
        if (scale > 1) {
            ui.big(notice.title(), x, y + art + (scale == 2 ? 3 : 5), scale, Ui.withAlpha(Ui.GOLD, alpha));
        } else {
            ui.centredParagraph(notice.title(), x, y + art + 7, room * 2, Ui.withAlpha(Ui.GOLD, alpha));
        }
        ui.centredParagraph(notice.detail(), x, y + under, room * 2, Ui.withAlpha(Ui.BONE, alpha));
        ui.graphics.pose().popPose();
    }

    /** What it is about and one or two lines, small: it must not stand between the player and an enemy. */
    private static void renderHint(Ui ui, int y) {
        NoticePayload hint = HINTS.element();
        float alpha = alpha(hintAge + ui.partial, HINT_TICKS);
        if (alpha < 0.05F) {
            return;
        }
        int x = ui.width / 2;
        int room = Math.min(x - 4, (int) MapHud.besides(ui.graphics, ui.partial, y, y + 50)) - AIR;
        int most = Math.min(HINT_WIDTH, room * 2);
        List<FormattedCharSequence> lines = ui.font.split(hint.detail(), most);
        ui.graphics.pose().pushPose();
        ui.graphics.pose().translate(0, 0, 250);
        int text = Math.max(widest(ui, lines), ui.font.width(hint.title())) / 2;
        renderBand(ui, x, y, Math.min(room + AIR, text + 60), text, 19 + lines.size() * Ui.LINE, alpha);
        ui.centred(hint.title(), x, y + 5, Ui.withAlpha(Ui.GOLD, alpha));
        ui.centredParagraph(hint.detail(), x, y + 17, most, Ui.withAlpha(Ui.BONE, alpha));
        ui.graphics.pose().popPose();
    }

    private static int widest(Ui ui, List<FormattedCharSequence> lines) {
        return lines.stream().mapToInt(ui.font::width).max().orElse(0);
    }

    /**
     * A dark band that fades towards its sides, between two threads of hot metal.
     *
     * @param words half their width: it never fades under them
     */
    private static void renderBand(Ui ui, int x, int y, int half, int words, int height, float alpha) {
        Quads q = Quads.begin(ui.graphics);
        int dark = Ui.withAlpha(0xFF0B080C, alpha * 0.8F);
        int hot = Ui.withAlpha(0xFFFF8A2B, alpha * 0.9F);
        int core = Math.min(half, Math.max(half * 3 / 5, words + 1));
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
        renderBand(ui, x, y, Math.min(x - 2, text / 2 + 14), text / 2, SMALL, alpha); // No wider: the tree goes on beside it.
        ui.centred(notice.title(), x, y + 4, Ui.withAlpha(Ui.GOLD, alpha));
        ui.graphics.pose().popPose();
    }

    /** Whether the forge's own screen has one on now. */
    static boolean smallShows() {
        return !WAITING.isEmpty() && age != UNSEEN;
    }

    private static float alpha(Ui ui) {
        return alpha(age + ui.partial, LIFE_TICKS);
    }

    private static float alpha(float t, int life) {
        return Math.min(1, Math.min(t / FADE_TICKS, (life - t) / FADE_TICKS));
    }
}
