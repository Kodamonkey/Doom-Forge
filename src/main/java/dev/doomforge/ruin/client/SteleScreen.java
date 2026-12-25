package dev.doomforge.ruin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.doomforge.DoomForge;
import dev.doomforge.ruin.net.StelePayload;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The words of a stele, on its stone. They light up line by line, as if somebody were blowing on them. The world
 * goes on behind, so any key or click closes it.
 */
public final class SteleScreen extends Screen {
    private static final ResourceLocation STONE = texture("stele");
    private static final ResourceLocation GLOW = texture("stele_glow");
    private static final int SHEET = 256;
    private static final int WIDTH = 248;
    private static final int HEIGHT = 168;
    private static final int TEXT_WIDTH = 188;
    private static final int LINE = 12;
    /** Ticks from one line to the next, and until a line has all its light. */
    private static final float PACE = 7;
    private static final float KINDLE = 10;
    /** The click that opened it, still held, must not close it. */
    private static final int DEAF_TICKS = 4;

    private List<FormattedCharSequence> lines = List.of();
    private int age;

    private SteleScreen(Component words) {
        super(words);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/gui/" + name + ".png");
    }

    public static void open(StelePayload payload) {
        Minecraft.getInstance().setScreen(new SteleScreen(Component.translatable("stele.doomforge." + payload.text())));
    }

    @Override
    protected void init() {
        lines = font.split(title, TEXT_WIDTH);
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        int dark = (int) (0x90 * Mth.clamp((age + partial) / 5, 0, 1));
        graphics.fillGradient(0, 0, width, height, dark << 24, Math.min(255, dark + 0x20) << 24);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        float time = age + minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2 + Math.round(6 * Mth.square(1 - Mth.clamp(time / 6, 0, 1)));
        RenderSystem.enableBlend();
        graphics.blit(STONE, left, top, 0, 0, WIDTH, HEIGHT, SHEET, SHEET);
        graphics.setColor(1, 1, 1, Mth.clamp(time / 12, 0, 1) * (0.78F + 0.22F * Mth.sin(time * 0.13F)));
        graphics.blit(GLOW, left, top, 0, 0, WIDTH, HEIGHT, SHEET, SHEET);
        graphics.setColor(1, 1, 1, 1);
        int y = top + (HEIGHT - lines.size() * LINE) / 2 + 2;
        for (int i = 0; i < lines.size(); i++) {
            float lit = Mth.clamp((time - 5 - i * PACE) / KINDLE, 0, 1);
            if (lit > 0.03F) {
                FormattedCharSequence line = lines.get(i);
                graphics.drawString(font, line, (width - font.width(line)) / 2, y + i * LINE, colour(lit), true);
            }
        }
        RenderSystem.disableBlend();
    }

    /** From dark ember, through orange, to the colour of bone. */
    private static int colour(float lit) {
        float a = Mth.clamp(lit * 2, 0, 1);
        float b = Mth.clamp(lit * 2 - 1, 0, 1);
        int red = (int) Mth.lerp(b, Mth.lerp(a, 0x5A, 0xFF), 0xF0);
        int green = (int) Mth.lerp(b, Mth.lerp(a, 0x18, 0x9A), 0xE4);
        int blue = (int) Mth.lerp(b, Mth.lerp(a, 0x10, 0x3C), 0xD0);
        return Math.max(8, (int) (255 * a)) << 24 | red << 16 | green << 8 | blue;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        close();
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        close();
        return true;
    }

    private void close() {
        if (age >= DEAF_TICKS) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
