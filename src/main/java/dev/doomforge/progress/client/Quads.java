package dev.doomforge.progress.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/**
 * Many plain rectangles in one go. {@code GuiGraphics.fill} sends each to the graphics card by itself, and the
 * molten metal alone is made of more than a thousand.
 */
final class Quads {
    private final Matrix4f pose;
    private final BufferBuilder builder;

    private Quads(Matrix4f pose, BufferBuilder builder) {
        this.pose = pose;
        this.builder = builder;
    }

    /** Nothing else can be drawn until {@link #end}. */
    static Quads begin(GuiGraphics graphics) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        return start(graphics);
    }

    /** Adds its light to what is under it. */
    static Quads beginGlowing(GuiGraphics graphics) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        return start(graphics);
    }

    private static Quads start(GuiGraphics graphics) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return new Quads(graphics.pose().last().pose(),
                Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR));
    }

    void rect(float x, float y, float width, float height, int argb) {
        gradient(x, y, width, height, argb, argb);
    }

    /** From one colour above to another below. */
    void gradient(float x, float y, float width, float height, int above, int below) {
        builder.addVertex(pose, x, y, 0).setColor(above);
        builder.addVertex(pose, x, y + height, 0).setColor(below);
        builder.addVertex(pose, x + width, y + height, 0).setColor(below);
        builder.addVertex(pose, x + width, y, 0).setColor(above);
    }

    /** From one colour on the left to another on the right. */
    void fade(float x, float y, float width, float height, int left, int right) {
        builder.addVertex(pose, x, y, 0).setColor(left);
        builder.addVertex(pose, x, y + height, 0).setColor(left);
        builder.addVertex(pose, x + width, y + height, 0).setColor(right);
        builder.addVertex(pose, x + width, y, 0).setColor(right);
    }

    void end() {
        MeshData mesh = builder.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.defaultBlendFunc();
    }
}
