package dev.doomforge.progress.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.doomforge.DoomForge;
import dev.doomforge.progress.core.Seal;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.FormattedCharSequence;

/** One frame of the forge's screen: where to draw, how much room there is, where the mouse is, and the pieces of its art. */
final class Ui {
    static final int GOLD = 0xFFFFC857;
    static final int BONE = 0xFFE8DCCB;
    static final int ASH = 0xFFA99CA0;
    static final int DIM = 0xFF75696F;
    static final int ORANGE = 0xFFFF8A2B;
    static final int GREEN = 0xFF5BE89A;
    static final int RED = 0xFFFF6B4A;

    static final int LINE = 10;
    static final int HEARTH = 48;
    static final int SEAL = 32;
    static final int GATE_WIDTH = 128;
    static final int GATE_HEIGHT = 96;
    private static final int HEARTH_FRAMES = 8;
    private static final int FRAME = 33;

    private static final ResourceLocation ICONS = texture("icons");
    private static final ResourceLocation FRAMES = texture("frames");
    private static final ResourceLocation HEARTHS = texture("hearth");
    private static final ResourceLocation SEALS = texture("seals");
    private static final ResourceLocation GATE = texture("gate");
    private static final ResourceLocation ANVIL = texture("anvil");
    private static final ResourceLocation WALL = texture("wall");
    private static final ResourceLocation PANEL = texture("panel");
    private static final ResourceLocation EMBER = texture("ember");
    private static final ResourceLocation GLOW = texture("glow");

    /** The rhombuses, in the order of their texture. */
    enum Frame { COLD, NEAR, OWNED, CHOSEN }

    GuiGraphics graphics;
    Font font;
    /** Pixels of the interface for each one of the drawing. */
    int zoom = 1;
    int width;
    int height;
    int mouseX;
    int mouseY;
    /** Ticks since the screen was opened, with the part of the current one. */
    float time;
    float partial;

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/gui/forge/" + name + ".png");
    }

    boolean mouseIn(int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** Scissors do not follow the pose: they have to be told the zoom. */
    void clip(int x0, int y0, int x1, int y1) {
        graphics.enableScissor(x0 * zoom, y0 * zoom, x1 * zoom, y1 * zoom);
    }

    void unclip() {
        graphics.disableScissor();
    }

    void text(Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, true);
    }

    void text(String text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, true);
    }

    void centred(Component text, int x, int y, int color) {
        graphics.drawString(font, text, x - font.width(text) / 2, y, color, true);
    }

    /** Larger letters, still on whole pixels when {@code scale} is. */
    void big(Component text, int x, int y, float scale, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, -font.width(text) / 2, 0, color, true);
        graphics.pose().popPose();
    }

    /** Draws a paragraph and says how tall it was. */
    int paragraph(FormattedText text, int x, int y, int w, int color) {
        List<FormattedCharSequence> lines = font.split(text, w);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x, y + i * LINE, color, true);
        }
        return lines.size() * LINE;
    }

    /** The same, each line centred on {@code x}. */
    int centredParagraph(FormattedText text, int x, int y, int w, int color) {
        List<FormattedCharSequence> lines = font.split(text, w);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x - font.width(lines.get(i)) / 2, y + i * LINE, color, true);
        }
        return lines.size() * LINE;
    }

    /** Fits in {@code w}, with dots at the end if it did not. */
    void cropped(Component text, int x, int y, int w, int color) {
        if (font.width(text) <= w) {
            text(text, x, y, color);
        } else {
            text(font.plainSubstrByWidth(text.getString(), w - font.width("...")) + "...", x, y, color);
        }
    }

    static int keyWidth(Font font, Component key) {
        return Math.max(13, font.width(key) + 8);
    }

    /** A key of the keyboard. Says how wide it is. */
    int keycap(Component key, int x, int y, boolean bright) {
        int w = keyWidth(font, key);
        Quads q = Quads.begin(graphics);
        q.rect(x, y, w, 13, 0xFF0B090D);
        q.rect(x + 1, y + 1, w - 2, 11, bright ? 0xFF8A7B78 : 0xFF3A3236);
        q.rect(x + 1, y + 1, w - 2, 9, bright ? 0xFFD8CBBE : 0xFF544A4E);
        q.end();
        graphics.drawString(font, key, x + (w - font.width(key) + 1) / 2, y + 2, bright ? 0xFF2A2027 : 0xFF9A8E92, false);
        return w;
    }

    /** Part of a texture, from its row 0, in a room of another size and with a colour over it. */
    void picture(ResourceLocation texture, int x, int y, int w, int h, int u, int uWidth, int vHeight, int sheetWidth,
            int sheetHeight, int rgb) {
        RenderSystem.enableBlend();
        graphics.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, 1);
        graphics.blit(texture, x, y, w, h, u, 0, uWidth, vHeight, sheetWidth, sheetHeight);
        graphics.setColor(1, 1, 1, 1);
    }

    void ember(int x, int y, boolean lit) {
        blit(EMBER, x, y, lit ? 0 : 9, 0, 9, 9, 18, 9);
    }

    void icon(int index, int x, int y, boolean lit) {
        blit(ICONS, x, y, index % 8 * 16, index / 8 * 16 + (lit ? 0 : 48), 16, 16, 128, 96);
    }

    /** Centred on a point, as everything that hangs from the tree. */
    void frame(Frame frame, int x, int y) {
        blit(FRAMES, x - FRAME / 2, y - FRAME / 2, frame.ordinal() * FRAME, 0, FRAME, FRAME, FRAME * 4, FRAME);
    }

    void hearth(int x, int y, boolean lit) {
        int frame = lit ? (int) (time / 2.5F) % HEARTH_FRAMES : HEARTH_FRAMES;
        blit(HEARTHS, x - HEARTH / 2, y - HEARTH / 2, frame * HEARTH, 0, HEARTH, HEARTH, HEARTH * 9, HEARTH);
    }

    void seal(Seal seal, int x, int y, boolean won) {
        blit(SEALS, x, y, seal.ordinal() * SEAL, won ? 0 : SEAL, SEAL, SEAL, SEAL * 3, SEAL * 2);
    }

    void gate(int x, int y, boolean open) {
        blit(GATE, x, y, open ? GATE_WIDTH : 0, 0, GATE_WIDTH, GATE_HEIGHT, GATE_WIDTH * 2, GATE_HEIGHT);
    }

    void anvil(int x, int y) {
        blit(ANVIL, x, y, 0, 0, 48, 18, 48, 18);
    }

    /** The stones behind everything, moved by so much. */
    void wall(int x, int y, int w, int h, int shiftX, int shiftY) {
        graphics.blit(WALL, x, y, Mth.positiveModulo(shiftX, 64), Mth.positiveModulo(shiftY, 64), w, h, 64, 64);
    }

    /** A plate of dark iron, cut in nine so that its corners never stretch. */
    void panel(int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        int[] xs = {x, x + 8, x + w - 8};
        int[] ys = {y, y + 8, y + h - 8};
        int[] ws = {8, w - 16, 8};
        int[] hs = {8, h - 16, 8};
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                graphics.blit(PANEL, xs[i], ys[j], ws[i], hs[j], i * 8, j * 8, 8, 8, 24, 24);
            }
        }
    }

    /** A soft light centred on a point. */
    void glow(int x, int y, int size, int rgb, float strength) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        graphics.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, Mth.clamp(strength, 0, 1));
        graphics.blit(GLOW, x - size / 2, y - size / 2, size, size, 0, 0, 64, 64, 64, 64);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    private void blit(ResourceLocation texture, int x, int y, int u, int v, int w, int h, int sheetWidth, int sheetHeight) {
        RenderSystem.enableBlend();
        graphics.blit(texture, x, y, u, v, w, h, sheetWidth, sheetHeight);
    }

    /** From 0 to 1 and back, once every {@code ticks}. */
    float pulse(float ticks) {
        return 0.5F + 0.5F * Mth.sin(time * Mth.TWO_PI / ticks);
    }

    /** A number from 0 to 1 that is always the same for the same {@code i} and has nothing to do with the next one's. */
    static float scatter(int i) {
        return ((i + 1) * 0x9E3779B1 >>> 8 ^ (i + 1) * 0x85EBCA77 >>> 11) % 4096 / 4096F;
    }

    static int withAlpha(int argb, float alpha) {
        return FastColor.ARGB32.color((int) (Mth.clamp(alpha, 0, 1) * 255), argb);
    }

    static int mix(float t, int from, int to) {
        return FastColor.ARGB32.lerp(Mth.clamp(t, 0, 1), from, to);
    }
}
