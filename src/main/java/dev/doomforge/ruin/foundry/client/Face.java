package dev.doomforge.ruin.foundry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Draws rectangles of a texture in the world. */
final class Face {
    private Face() {
    }

    /**
     * @param corner the lower left corner for whoever looks at it
     * @param right  to its lower right corner
     * @param up     to its upper left corner
     * @param out    where it looks
     * @param grey   from 0 to 255; how bright it is where it adds light
     */
    static void draw(PoseStack.Pose pose, VertexConsumer to, Vec3 corner, Vec3 right, Vec3 up, Direction out,
            float u0, float v0, float u1, float v1, int grey, int light) {
        vertex(pose, to, corner, out, u0, v1, grey, light);
        vertex(pose, to, corner.add(right), out, u1, v1, grey, light);
        vertex(pose, to, corner.add(right).add(up), out, u1, v0, grey, light);
        vertex(pose, to, corner.add(up), out, u0, v0, grey, light);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer to, Vec3 at, Direction out, float u, float v, int grey, int light) {
        to.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(grey, grey, grey, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, out.getStepX(), out.getStepY(), out.getStepZ());
    }
}
