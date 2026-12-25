package dev.doomforge.murk.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** A box of one colour around the eyes, between the sky and the land. For {@code AFTER_SKY} only. */
public final class SkyVeil {
    private static final float VEIL_SIZE = 50;

    private SkyVeil() {
    }

    public static void draw(Matrix4f pose, Vec3 c, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    float u = corner == 1 || corner == 2 ? VEIL_SIZE : -VEIL_SIZE;
                    float v = corner >= 2 ? VEIL_SIZE : -VEIL_SIZE;
                    float w = side * VEIL_SIZE;
                    out.addVertex(pose, axis == 0 ? w : u, axis == 1 ? w : axis == 0 ? u : v, axis == 2 ? w : v)
                            .setColor((float) c.x, (float) c.y, (float) c.z, alpha);
                }
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}
