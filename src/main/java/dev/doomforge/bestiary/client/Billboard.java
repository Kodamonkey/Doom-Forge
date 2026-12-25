package dev.doomforge.bestiary.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A picture that always faces the camera and shines by itself. */
final class Billboard {
    private Billboard() {
    }

    /** @param at from the camera; @param half of its side; @param turn in its own plane, in radians */
    static void draw(VertexConsumer out, Vector3f at, Quaternionf camera, float half, float turn, int colour) {
        float cos = Mth.cos(turn) * half;
        float sin = Mth.sin(turn) * half;
        Vector3f right = new Vector3f(cos, sin, 0).rotate(camera);
        Vector3f up = new Vector3f(-sin, cos, 0).rotate(camera);
        corner(out, at, right, up, -1, -1, 0, 1, colour);
        corner(out, at, right, up, 1, -1, 1, 1, colour);
        corner(out, at, right, up, 1, 1, 1, 0, colour);
        corner(out, at, right, up, -1, 1, 0, 0, colour);
    }

    private static void corner(VertexConsumer out, Vector3f at, Vector3f right, Vector3f up, float a, float b, float u,
            float v, int colour) {
        out.addVertex(at.x + right.x * a + up.x * b, at.y + right.y * a + up.y * b, at.z + right.z * a + up.z * b)
                .setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0, 1, 0);
    }
}
