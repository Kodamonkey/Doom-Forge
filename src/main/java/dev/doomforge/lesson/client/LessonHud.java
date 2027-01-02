package dev.doomforge.lesson.client;

import dev.doomforge.DoomForge;
import dev.doomforge.grave.client.MapHud;
import dev.doomforge.lesson.LessonView;
import dev.doomforge.lesson.core.Goal;
import dev.doomforge.lesson.core.Mark;
import dev.doomforge.lesson.core.Phase;
import dev.doomforge.lesson.core.Strip;
import dev.doomforge.mobility.client.MobilityKeys;
import dev.doomforge.progress.client.ForgeScreen;
import dev.doomforge.progress.core.Ability;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * What is asked of whoever is in a lesson, at the top of the view: the step with their own keys, how much of it is done, why it
 * did not come out, and, where all there is to learn is the moment, a strip with theirs on it.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class LessonHud {
    private static final int TOP = 5;
    private static final int PAD = 6;
    private static final int ROW = 10;
    private static final int WIDTH = 236;
    private static final int GAP = 4;
    private static final int STRIP = 120;
    private static final int PIP = 7;

    private static final int GOLD = 0xFFFFC857;
    private static final int BONE = 0xFFF2E8D8;
    private static final int ASH = 0xFFA99CA0;
    private static final int ORANGE = 0xFFFF9A3C;
    private static final int RED = 0xFFFF6B4A;
    private static final int GREEN = 0xFF7BE8A4;
    private static final int BACK = 0xD0110D11;
    private static final int EDGE = 0xFF5A4038;

    private static final PressSight PRESS = new PressSight();
    private static boolean crowded;

    private LessonHud() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "lesson"), LessonHud::render);
    }

    /** Once the hands and the guard of this tick are decided. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LessonView view = mc.player == null ? null : LessonView.of(mc.player).orElse(null);
        if (view == null || view.phase() != Phase.PLAY || !view.goal().map(Goal::strip).orElse(false)) {
            PRESS.clear();
        } else if (!mc.isPaused()) {
            PRESS.tick(mc.player, view.lesson());
        }
    }

    // What it says.

    /** For the playtest: every line of it, as it is read. */
    public static List<String> written() {
        Minecraft mc = Minecraft.getInstance();
        LessonView view = mc.player == null ? null : LessonView.of(mc.player).orElse(null);
        if (view == null) {
            return List.of();
        }
        List<String> lines = new ArrayList<>(List.of(title(view).getString(), asked(view).getString()));
        Component says = says(view);
        if (says != null) {
            lines.add(says.getString());
        }
        return lines;
    }

    /** For the playtest: the name ran into the number of the step the last time that it was drawn. */
    public static boolean crowded() {
        return crowded;
    }

    private static Component title(LessonView view) {
        return view.lesson() == null ? text("trying", Component.translatable("ability.doomforge." + name(view.tried())))
                : text(view.lesson().id());
    }

    private static Component asked(LessonView view) {
        if (view.lesson() == null) {
            List<Component> keys = ForgeScreen.keys(view.tried());
            Component about = Component.translatable("ability.doomforge." + name(view.tried()) + ".about");
            if (keys.isEmpty()) {
                return about;
            }
            MutableComponent all = Component.empty();
            for (int i = 0; i < keys.size(); i++) {
                all.append(i == 0 ? "" : " + ").append(keys.get(i).copy().withColor(GOLD));
            }
            return all.append(": ").append(about);
        }
        return view.phase() == Phase.PLAY || view.phase() == Phase.SHOW ? view.goal().map(LessonHud::goal).orElse(Component.empty())
                : Component.empty();
    }

    /** With the names of the keys as they have them. Each text uses those that it needs, by their place. */
    private static Component goal(Goal goal) {
        Options options = Minecraft.getInstance().options;
        return text("goal." + goal.id(), key(options.keyAttack.getTranslatedKeyMessage()), key(options.keyUse.getTranslatedKeyMessage()),
                key(MobilityKeys.DASH.getTranslatedKeyMessage()), key(options.keyJump.getTranslatedKeyMessage()),
                key(options.keyShift.getTranslatedKeyMessage()));
    }

    private static Component key(Component key) {
        return key.copy().withColor(GOLD);
    }

    /** Under it, one thing at a time. */
    @Nullable
    private static Component says(LessonView view) {
        Component cause = view.cause() == null ? null : text("cause." + view.cause().name().toLowerCase(Locale.ROOT)).withColor(RED);
        return switch (view.phase()) {
            case GREET, TRY -> null;
            case SHOW -> cause == null ? text("watch").withColor(ASH)
                    : Component.empty().append(cause).append("  ").append(text("watch").withColor(ASH));
            case PLAY -> view.far() ? text("come_closer").withColor(ORANGE) : cause;
            case PASSED -> text("good").withColor(GREEN);
            case DONE -> text("done").withColor(GREEN);
            case PUT_OFF -> text("put_off").withColor(BONE);
        };
    }

    private static String name(Ability ability) {
        return ability.name().toLowerCase(Locale.ROOT);
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("lesson.doomforge." + key, args);
    }

    // How it is drawn.

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LessonView view = mc.player == null || mc.options.hideGui || mc.screen != null ? null : LessonView.of(mc.player).orElse(null);
        if (view == null) {
            return;
        }
        Font font = mc.font;
        float partial = delta.getGameTimeDeltaPartialTick(false);
        int room = (int) MapHud.besides(graphics, partial, TOP, TOP + 64) * 2 - 8;
        int inner = Math.min(WIDTH, Math.max(120, room)) - PAD * 2;
        List<FormattedCharSequence> asked = font.split(asked(view), inner);
        Component says = says(view);
        boolean strip = PRESS.strip() != null;
        int high = PAD * 2 + ROW + asked.size() * ROW + (asked.isEmpty() ? 0 : 2) + (view.marks().isEmpty() || !playing(view) ? 0 : PIP + GAP)
                + (strip ? 7 + GAP : 0) + (says == null ? 0 : ROW + 1) - 2;
        int left = (graphics.guiWidth() - inner) / 2;
        int y = TOP;
        graphics.fill(left - PAD - 1, y, left + inner + PAD + 1, y + high + 2, EDGE);
        graphics.fill(left - PAD, y + 1, left + inner + PAD, y + high + 1, BACK);
        y += PAD;
        graphics.drawString(font, title(view), left, y, GOLD);
        if (view.number() > 0) {
            Component step = text("step", view.number(), view.of());
            crowded = font.width(title(view)) + GAP * 2 > inner - font.width(step);
            graphics.drawString(font, step, left + inner - font.width(step), y, ASH);
        }
        y += ROW + 2;
        for (FormattedCharSequence line : asked) {
            graphics.drawString(font, line, left, y, BONE);
            y += ROW;
        }
        if (!view.marks().isEmpty() && playing(view)) {
            pips(graphics, view.marks(), left, y + 1);
            y += PIP + GAP;
        }
        if (strip) {
            strip(graphics, left, y + 1, Math.min(STRIP, inner), partial);
            y += 7 + GAP;
        }
        if (says != null) {
            graphics.drawString(font, says, left, y + 1, BONE);
        }
    }

    private static boolean playing(LessonView view) {
        return view.phase() == Phase.PLAY;
    }

    private static void pips(GuiGraphics graphics, List<Mark> marks, int x, int y) {
        for (Mark mark : marks) {
            int colour = switch (mark) {
                case EMPTY -> 0xFF4A3D42;
                case DONE -> ORANGE;
                case JUST -> 0xFFFFF0B0;
                case MISSED -> 0xFF8A2A1E;
            };
            diamond(graphics, x + PIP / 2, y + PIP / 2, PIP / 2, colour);
            if (mark == Mark.EMPTY) {
                diamond(graphics, x + PIP / 2, y + PIP / 2, PIP / 2 - 1, 0xFF1B161B);
            }
            x += PIP + 4;
        }
    }

    private static void diamond(GuiGraphics graphics, int x, int y, int size, int colour) {
        for (int r = -size; r <= size; r++) {
            int half = size - Math.abs(r);
            graphics.fill(x - half, y + r, x + half + 1, y + r + 1, colour);
        }
    }

    private static void strip(GuiGraphics graphics, int x, int y, int wide, float partial) {
        Strip strip = PRESS.strip();
        graphics.fill(x - 1, y, x + wide + 1, y + 7, 0xFF3A2F34);
        graphics.fill(x, y + 1, x + wide, y + 6, 0xFF171217);
        graphics.fill(x + at(strip.along(strip.from()), wide), y + 1, x + at(strip.along(strip.to() + 1), wide), y + 6, 0xFF9A4A16);
        if (strip.bestFrom() <= strip.to()) {
            graphics.fill(x + at(strip.along(strip.bestFrom()), wide), y + 1, x + at(strip.along(strip.to() + 1), wide), y + 6, 0xFFFFC857);
        }
        if (PRESS.moves()) {
            int now = x + at(PRESS.along(partial), wide);
            graphics.fill(now, y, now + 1, y + 7, 0xFFFFFFFF);
        }
        if (PRESS.pressed()) {
            int press = PRESS.press();
            int colour = strip.best(press) ? 0xFFFFFFFF : strip.good(press) ? GREEN : RED;
            int at = x + at(strip.along(press + 0.5), wide);
            graphics.fill(at - 1, y - 2, at + 2, y + 9, 0xFF0B080B);
            graphics.fill(at, y - 1, at + 1, y + 8, colour);
        }
    }

    private static int at(float share, int wide) {
        return Math.round(share * wide);
    }
}
