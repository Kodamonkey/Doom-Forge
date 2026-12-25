package dev.doomforge.deep.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.doomforge.deep.core.HallPlan;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Flat light on the floor: rings, strips and wedges. All of it around the origin of the pose it is given. */
public final class FloorLight {
    /** Covers what is under it. */
    public static final RenderType FLAT = type("doomforge_floor_flat", RenderStateShard.TRANSLUCENT_TRANSPARENCY);
    /** Adds to it. */
    public static final RenderType BRIGHT = type("doomforge_floor_bright", RenderStateShard.LIGHTNING_TRANSPARENCY);
    private static final double WEDGE = HallPlan.wedgeWidth();

    private FloorLight() {
    }

    private static RenderType type(String name, RenderStateShard.TransparencyStateShard transparency) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                        .setTransparencyState(transparency)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .createCompositeState(false));
    }

    public static int argb(int rgb, float alpha) {
        return FastColor.ARGB32.color(Mth.clamp((int) (alpha * 255), 0, 255), rgb);
    }

    public static int mix(int a, int b, float share) {
        return FastColor.ARGB32.lerp(Mth.clamp(share, 0, 1), a | 0xFF000000, b | 0xFF000000) & 0xFFFFFF;
    }

    /** Between two radii, from one colour inside to another outside. Angles from the south towards the east. */
    public static void arc(VertexConsumer out, PoseStack.Pose pose, double from, double to, double r0, double r1, float y,
            int inner, int outer, int steps) {
        double step = (to - from) / steps;
        for (int i = 0; i < steps; i++) {
            float s0 = (float) Math.sin(from + step * i);
            float c0 = (float) Math.cos(from + step * i);
            float s1 = (float) Math.sin(from + step * (i + 1));
            float c1 = (float) Math.cos(from + step * (i + 1));
            out.addVertex(pose, s0 * (float) r0, y, c0 * (float) r0).setColor(inner);
            out.addVertex(pose, s1 * (float) r0, y, c1 * (float) r0).setColor(inner);
            out.addVertex(pose, s1 * (float) r1, y, c1 * (float) r1).setColor(outer);
            out.addVertex(pose, s0 * (float) r1, y, c0 * (float) r1).setColor(outer);
        }
    }

    public static void ring(VertexConsumer out, PoseStack.Pose pose, double r0, double r1, float y, int inner, int outer) {
        arc(out, pose, 0, 2 * Math.PI, r0, r1, y, inner, outer, 40);
    }

    /** From z0 to z1 ahead, between two sides. */
    public static void strip(VertexConsumer out, PoseStack.Pose pose, float x0, float x1, float z0, float z1, float y, int near, int far) {
        out.addVertex(pose, x0, y, z0).setColor(near);
        out.addVertex(pose, x1, y, z0).setColor(near);
        out.addVertex(pose, x1, y, z1).setColor(far);
        out.addVertex(pose, x0, y, z1).setColor(far);
    }

    /** One wedge of the hall without its border, which is drawn {@code thick} blocks wide and brighter. */
    static void wedge(VertexConsumer out, PoseStack.Pose pose, int wedge, double end, float y, int fill, int border, float thick) {
        double from = wedge * WEDGE;
        arc(out, pose, from, from + WEDGE, HallPlan.HEARTH, end, y, fill, fill, 9);
        arc(out, pose, from, from + WEDGE, HallPlan.HEARTH, HallPlan.HEARTH + thick, y + 0.005F, border, border, 4);
        arc(out, pose, from, from + WEDGE, end - thick, end, y + 0.005F, border, border, 12);
        side(out, pose, from, 1, end, y + 0.005F, border, thick);
        side(out, pose, from + WEDGE, -1, end, y + 0.005F, border, thick);
    }

    /** A straight line out from the middle, as wide at one end as at the other. */
    private static void side(VertexConsumer out, PoseStack.Pose pose, double angle, int inwards, double end, float y, int colour, float thick) {
        float s = (float) Math.sin(angle);
        float c = (float) Math.cos(angle);
        float ax = c * thick * inwards;
        float az = -s * thick * inwards;
        float r0 = (float) HallPlan.HEARTH;
        float r1 = (float) end;
        out.addVertex(pose, s * r0, y, c * r0).setColor(colour);
        out.addVertex(pose, s * r0 + ax, y, c * r0 + az).setColor(colour);
        out.addVertex(pose, s * r1 + ax, y, c * r1 + az).setColor(colour);
        out.addVertex(pose, s * r1, y, c * r1).setColor(colour);
    }
}
