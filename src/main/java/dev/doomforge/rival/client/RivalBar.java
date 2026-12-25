package dev.doomforge.rival.client;

import dev.doomforge.DoomForge;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.core.Stance;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/**
 * The health of any {@link Rival} in an iron mould, filled with the colour of its own bar, and its posture under it.
 * The notches are those of its overlay.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class RivalBar {
    private static final ResourceLocation ART = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/gui/rival_bar.png");
    private static final int WIDTH = 190;
    private static final int HEIGHT = 13;
    /** Inside of the mould. */
    private static final int LEFT = 7;
    private static final int TOP = 4;
    private static final int INNER = 176;
    private static final int BAR = 5;
    /** Where the colours begin in the picture, one under another in the order of {@link BossEvent.BossBarColor}. */
    private static final int COLOURS = 16;
    private static final int POSTURE = 110;
    /** Without a new frame for this long, it is no longer on the screen. */
    private static final long GONE_MILLIS = 250;

    /** What a bar has shown: the health just lost stays for a moment. */
    private static final class Trail {
        private float behind = 1;
        private long at;
    }

    private static final Map<LerpingBossEvent, Trail> TRAILS = new WeakHashMap<>();
    private static final Map<Rival, Long> DRAWN_AT = new WeakHashMap<>();

    private RivalBar() {
    }

    /** Its posture is already on the screen, under its health. */
    static boolean shows(Rival rival) {
        Long at = DRAWN_AT.get(rival);
        return at != null && Util.getMillis() - at < GONE_MILLIS;
    }

    @SubscribeEvent
    public static void onBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent bar = event.getBossEvent();
        Rival rival = owner(bar);
        if (rival == null) {
            return;
        }
        event.setCanceled(true);
        event.setIncrement(HEIGHT + 20);
        DRAWN_AT.put(rival, Util.getMillis());
        draw(event.getGuiGraphics(), rival, bar, event.getY());
    }

    @Nullable
    private static Rival owner(LerpingBossEvent bar) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof Rival rival && rival.owns(bar.getId())) {
                    return rival;
                }
            }
        }
        return null;
    }

    private static void draw(GuiGraphics graphics, Rival rival, LerpingBossEvent bar, int top) {
        float health = bar.getProgress();
        Trail trail = TRAILS.computeIfAbsent(bar, b -> new Trail());
        long now = Util.getMillis();
        float passed = Math.min(100, now - trail.at) / 1000F;
        trail.at = now;
        trail.behind = Math.max(health, trail.behind - passed * 0.12F);

        Font font = Minecraft.getInstance().font;
        int middle = graphics.guiWidth() / 2;
        int x = middle - WIDTH / 2;
        int y = top + 1;
        graphics.drawString(font, bar.getName(), middle - font.width(bar.getName()) / 2, top - 8, 0xFFE4E6EE);
        graphics.blit(ART, x, y, 0, 0, WIDTH, HEIGHT, 256, 64);
        graphics.fill(x + LEFT, y + TOP, x + LEFT + Mth.ceil(INNER * trail.behind), y + TOP + BAR, 0xFF7E7A86);
        int left = health > 0 ? Math.max(1, Math.round(INNER * health)) : 0;
        graphics.blit(ART, x + LEFT, y + TOP, 0, COLOURS + BAR * bar.getColor().ordinal(), left, BAR, 256, 64);
        int parts = switch (bar.getOverlay()) {
            case PROGRESS -> 1;
            case NOTCHED_6 -> 6;
            case NOTCHED_10 -> 10;
            case NOTCHED_12 -> 12;
            case NOTCHED_20 -> 20;
        };
        for (int i = 1; i < parts; i++) {
            int at = x + LEFT + Math.round((float) INNER * i / parts);
            graphics.fill(at, y + TOP, at + 1, y + TOP + BAR, 0xFF0D0C10);
        }
        posture(graphics, rival, middle, y + HEIGHT);
    }

    /** It narrows from both sides, from amber to red; broken, it beats whole until the rival stands up again. */
    private static void posture(GuiGraphics graphics, Rival rival, int middle, int y) {
        boolean broken = rival.stance() == Stance.BROKEN;
        float share = broken ? 1 : rival.posture();
        if (!broken && share > 0.995F) {
            return;
        }
        int half = Math.round(POSTURE / 2F * share);
        int light = 0xFFFFD27A;
        int dark = 0xFFE08A2A;
        if (broken) {
            float beat = 0.72F + 0.28F * Mth.sin(Util.getMillis() / 50F * 0.7F);
            light = shade(0xFF, 0x8A, 0x6A, beat);
            dark = shade(0xE0, 0x32, 0x26, beat);
        } else if (share <= 0.35F) {
            light = 0xFFFF9A6A;
            dark = 0xFFE0502A;
        }
        graphics.fill(middle - POSTURE / 2 - 1, y, middle + POSTURE / 2 + 1, y + 5, 0xD00D0C10);
        graphics.fill(middle - half, y + 1, middle + half, y + 2, light);
        graphics.fill(middle - half, y + 2, middle + half, y + 4, dark);
    }

    private static int shade(int red, int green, int blue, float share) {
        return 0xFF << 24 | (int) (red * share) << 16 | (int) (green * share) << 8 | (int) (blue * share);
    }
}
