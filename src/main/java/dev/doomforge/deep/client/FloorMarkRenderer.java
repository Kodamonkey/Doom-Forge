package dev.doomforge.deep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.doomforge.deep.FloorMark;
import dev.doomforge.deep.core.HallPlan;
import dev.doomforge.deep.core.MarkShape;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * What the floor says. The border of a mark is there from its first tick and never moves; what fills it says how long
 * is left, and when it is full it burns. Pale on the dark iron, so that nobody has to look for it.
 */
final class FloorMarkRenderer extends EntityRenderer<FloorMark> {
    private static final int EMBER = 0xFF5A14;
    private static final int GOLD = 0xFFB43C;
    private static final int PALE = 0xFFF0C0;
    private static final float ON_FLOOR = 0.035F;
    private static final float FADE = 12;
    private final ModelPart blade;

    FloorMarkRenderer(EntityRendererProvider.Context context) {
        super(context);
        blade = context.bakeLayer(DeepClient.BODY).getChild("hips").getChild("belly").getChild("chest").getChild("arm_right")
                .getChild("fore_right").getChild("blade");
    }

    @Override
    public ResourceLocation getTextureLocation(FloorMark mark) {
        return VhalRenderer.BODY;
    }

    @Override
    public void render(FloorMark mark, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        float t = mark.tickCount + partialTick;
        float full = Mth.clamp(t / Math.max(1, mark.warn()), 0, 1);
        float burning = t - mark.warn();
        poses.pushPose();
        switch (mark.kind()) {
            case SLAG -> slag(mark, t, full, burning, poses, buffers);
            case FIRE -> fire(mark, t, full, burning, poses, buffers);
            case CHANNELS -> channels(mark, t, full, burning, poses, buffers);
            case LIGHT -> wayBack(t, poses, buffers);
            case BLADE -> blade(mark, t, poses, buffers);
        }
        poses.popPose();
    }

    private static float left(FloorMark mark, float burning) {
        return Mth.clamp((mark.burn() - burning) / FADE, 0, 1);
    }

    /** What burns breathes, and is brightest when it has just burst. */
    private static float heat(float burning) {
        return 0.42F + 0.08F * Mth.sin(burning * 0.55F) + 0.5F * Math.max(0, 1 - burning / 8);
    }

    private static int border(float full, float t) {
        // It beats faster when there is no time left.
        float beat = full > 0.6F ? 0.5F + 0.5F * Mth.sin(t * 1.5F) : 0;
        return FloorLight.mix(GOLD, PALE, Math.max(full * full, beat));
    }

    private static void slag(FloorMark mark, float t, float full, float burning, PoseStack poses, MultiBufferSource buffers) {
        PoseStack.Pose pose = poses.last();
        double r = mark.shape().size();
        VertexConsumer flat = buffers.getBuffer(FloorLight.FLAT);
        if (burning < 0) {
            int edge = border(full, t);
            FloorLight.ring(flat, pose, 0, r, ON_FLOOR, FloorLight.argb(EMBER, 0.18F), FloorLight.argb(EMBER, 0.34F));
            FloorLight.ring(flat, pose, 0, r * full, ON_FLOOR + 0.004F, FloorLight.argb(EMBER, 0.35F), FloorLight.argb(GOLD, 0.7F));
            FloorLight.ring(flat, pose, r - 0.16, r, ON_FLOOR + 0.008F, FloorLight.argb(edge, 0.95F), FloorLight.argb(edge, 0.95F));
            ball(mark, full, t, poses, buffers);
            return;
        }
        float left = left(mark, burning);
        float heat = heat(burning) * left;
        FloorLight.ring(flat, pose, 0, r, ON_FLOOR, FloorLight.argb(GOLD, heat), FloorLight.argb(EMBER, heat));
        FloorLight.ring(flat, pose, r - 0.12, r, ON_FLOOR + 0.004F, FloorLight.argb(GOLD, 0.8F * left), FloorLight.argb(GOLD, 0.8F * left));
    }

    /** A lump of slag that turns while it comes down. */
    private static void ball(FloorMark mark, float share, float t, PoseStack poses, MultiBufferSource buffers) {
        Vector3f from = mark.thrown();
        float up = from.y * (1 - share) + 4 * share * (1 - share) * 6;
        poses.pushPose();
        poses.translate(from.x * (1 - share), up + 0.3, from.z * (1 - share));
        poses.mulPose(Axis.YP.rotationDegrees(t * 23));
        poses.mulPose(Axis.XP.rotationDegrees(t * 31));
        VertexConsumer out = buffers.getBuffer(FloorLight.FLAT);
        cube(out, poses.last(), 0.34F, FloorLight.argb(0xFFE9A8, 1), FloorLight.argb(EMBER, 1));
        cube(buffers.getBuffer(FloorLight.BRIGHT), poses.last(), 0.55F, FloorLight.argb(EMBER, 0.35F), FloorLight.argb(EMBER, 0.12F));
        poses.popPose();
    }

    private static void cube(VertexConsumer out, PoseStack.Pose pose, float h, int a, int b) {
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    float u = corner == 1 || corner == 2 ? h : -h;
                    float v = corner >= 2 ? h : -h;
                    float w = side * h;
                    out.addVertex(pose, axis == 0 ? w : u, axis == 1 ? w : axis == 0 ? u : v, axis == 2 ? w : v)
                            .setColor(corner % 2 == 0 ? a : b);
                }
            }
        }
    }

    /** So that it is seen from the other end of the hall. */
    private static void halo(float t, float done, PoseStack poses, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(FloorLight.BRIGHT);
        float alpha = (0.3F + 0.25F * done) * Math.min(1, t / 20);
        for (int i = 0; i < 3; i++) {
            float a = i * Mth.PI / 3;
            float x = Mth.cos(a) * 0.9F;
            float y = Mth.sin(a) * 0.9F;
            for (int side = -1; side <= 1; side += 2) {
                out.addVertex(poses.last(), 0, 0, 0.2F).setColor(FloorLight.argb(GOLD, alpha));
                out.addVertex(poses.last(), 0, 0, -3.3F).setColor(FloorLight.argb(GOLD, alpha));
                out.addVertex(poses.last(), x * side, y * side, -3.6F).setColor(FloorLight.argb(EMBER, 0));
                out.addVertex(poses.last(), x * side, y * side, 0.5F).setColor(FloorLight.argb(EMBER, 0));
            }
        }
    }

    private static void fire(FloorMark mark, float t, float full, float burning, PoseStack poses, MultiBufferSource buffers) {
        MarkShape shape = mark.shape();
        poses.mulPose(Axis.YP.rotationDegrees(-mark.getYRot()));
        PoseStack.Pose pose = poses.last();
        VertexConsumer flat = buffers.getBuffer(FloorLight.FLAT);
        float half = (float) shape.width() / 2;
        float end = (float) shape.size();
        if (burning < 0) {
            int edge = FloorLight.argb(border(full, t), 0.95F);
            int dim = FloorLight.argb(EMBER, 0.24F);
            FloorLight.strip(flat, pose, -half, half, 0, end, ON_FLOOR, dim, dim);
            FloorLight.strip(flat, pose, -half, half, 0, end * full, ON_FLOOR + 0.004F, FloorLight.argb(EMBER, 0.4F),
                    FloorLight.argb(GOLD, 0.75F));
            FloorLight.strip(flat, pose, -half, -half + 0.14F, 0, end, ON_FLOOR + 0.008F, edge, edge);
            FloorLight.strip(flat, pose, half - 0.14F, half, 0, end, ON_FLOOR + 0.008F, edge, edge);
            FloorLight.strip(flat, pose, -half, half, end - 0.14F, end, ON_FLOOR + 0.008F, edge, edge);
            return;
        }
        float left = left(mark, burning);
        float heat = heat(burning) * left;
        int side = FloorLight.argb(EMBER, heat * 0.8F);
        int core = FloorLight.argb(PALE, heat);
        across(flat, pose, half, end, side, core);
        // Sheets of flame along the crack.
        VertexConsumer bright = buffers.getBuffer(FloorLight.BRIGHT);
        for (int i = 0; i < 9; i++) {
            float z = end * (i + 0.5F) / 9;
            float high = (0.9F + 0.35F * Mth.sin(burning * 0.7F + i * 2.1F)) * left * Math.min(1, burning / 2);
            flame(bright, pose, 0.12F * Mth.sin(i * 3.7F + burning * 0.3F), z, 0.5F, high, 0.55F);
        }
    }

    /** Hottest along the middle. */
    private static void across(VertexConsumer out, PoseStack.Pose pose, float half, float end, int side, int core) {
        for (int s = -1; s <= 1; s += 2) {
            out.addVertex(pose, 0, ON_FLOOR, 0).setColor(core);
            out.addVertex(pose, 0, ON_FLOOR, end).setColor(core);
            out.addVertex(pose, s * half, ON_FLOOR, end).setColor(side);
            out.addVertex(pose, s * half, ON_FLOOR, 0).setColor(side);
        }
    }

    /** Two crossed sheets that fade upwards. */
    private static void flame(VertexConsumer out, PoseStack.Pose pose, float x, float z, float half, float high, float alpha) {
        int low = FloorLight.argb(GOLD, alpha);
        int top = FloorLight.argb(EMBER, 0);
        for (int i = 0; i < 2; i++) {
            float dx = i == 0 ? half : 0;
            float dz = i == 0 ? 0 : half;
            out.addVertex(pose, x - dx, 0, z - dz).setColor(low);
            out.addVertex(pose, x + dx, 0, z + dz).setColor(low);
            out.addVertex(pose, x + dx * 0.35F, high, z + dz * 0.35F).setColor(top);
            out.addVertex(pose, x - dx * 0.35F, high, z - dz * 0.35F).setColor(top);
        }
    }

    private static void channels(FloorMark mark, float t, float full, float burning, PoseStack poses, MultiBufferSource buffers) {
        PoseStack.Pose pose = poses.last();
        VertexConsumer flat = buffers.getBuffer(FloorLight.FLAT);
        int third = (int) mark.shape().size();
        double end = HallPlan.FLOOR - 0.6;
        for (int wedge = third; wedge < HallPlan.WEDGES; wedge += HallPlan.THIRDS) {
            if (burning < 0) {
                float appear = Math.min(1, t / 5);
                FloorLight.wedge(flat, pose, wedge, end, ON_FLOOR, FloorLight.argb(EMBER, (0.12F + 0.3F * full) * appear),
                        FloorLight.argb(border(full, t), 0.95F * appear), 0.2F);
                double front = Mth.lerp(full, HallPlan.HEARTH, end);
                double from = wedge * HallPlan.wedgeWidth();
                FloorLight.arc(flat, pose, from, from + HallPlan.wedgeWidth(), Math.max(HallPlan.HEARTH, front - 2.5), front,
                        ON_FLOOR + 0.012F, FloorLight.argb(GOLD, 0), FloorLight.argb(GOLD, 0.6F), 9);
            } else {
                float left = left(mark, burning);
                FloorLight.wedge(flat, pose, wedge, end, ON_FLOOR, FloorLight.argb(EMBER, heat(burning) * left),
                        FloorLight.argb(GOLD, 0.85F * left), 0.2F);
            }
        }
        if (burning >= 0) {
            flames(third, burning, left(mark, burning), end, pose, buffers.getBuffer(FloorLight.BRIGHT));
        }
    }

    /** Along the channels, where the metal runs: down the middle of each wedge. */
    private static void flames(int third, float burning, float left, double end, PoseStack.Pose pose, VertexConsumer out) {
        float grown = Math.min(1, burning / 3) * left;
        for (int wedge = third; wedge < HallPlan.WEDGES; wedge += HallPlan.THIRDS) {
            for (int i = 0; i < 26; i++) {
                // Always the same places, spread as if at random.
                double r = Mth.lerp(Math.sqrt(Mth.frac(i * 0.618F + wedge * 0.27F)), HallPlan.HEARTH + 0.6, end - 0.6);
                double a = (wedge + 0.08 + 0.84 * Mth.frac(i * 0.755F + wedge * 0.41F)) * HallPlan.wedgeWidth();
                float high = (1.0F + 0.5F * Mth.sin(burning * 0.6F + i * 1.9F)) * grown;
                flame(out, pose, (float) (Math.sin(a) * r), (float) (Math.cos(a) * r), 0.55F, high, 0.5F);
            }
        }
    }

    /** The way back: a pillar of quiet light inside its arch. */
    private static void wayBack(float t, PoseStack poses, MultiBufferSource buffers) {
        PoseStack.Pose pose = poses.last();
        VertexConsumer out = buffers.getBuffer(FloorLight.BRIGHT);
        float grown = Math.min(1, t / 20);
        float breath = 0.9F + 0.1F * Mth.sin(t * 0.08F);
        FloorLight.ring(out, pose, 0, 1.5, ON_FLOOR, FloorLight.argb(PALE, 0.55F * grown), FloorLight.argb(GOLD, 0.1F));
        FloorLight.ring(out, pose, 1.35, 1.5, ON_FLOOR + 0.01F, FloorLight.argb(PALE, 0.9F * grown), FloorLight.argb(PALE, 0.9F * grown));
        for (int layer = 0; layer < 3; layer++) {
            float r = 0.45F + 0.38F * layer;
            float high = 5.2F * grown;
            int low = FloorLight.argb(layer == 0 ? PALE : GOLD, (0.34F - 0.08F * layer) * breath);
            int top = FloorLight.argb(GOLD, 0);
            int sides = 10;
            for (int i = 0; i < sides; i++) {
                float a0 = Mth.TWO_PI * i / sides + t * 0.01F * (layer + 1);
                float a1 = Mth.TWO_PI * (i + 1) / sides + t * 0.01F * (layer + 1);
                out.addVertex(pose, Mth.cos(a0) * r, 0.02F, Mth.sin(a0) * r).setColor(low);
                out.addVertex(pose, Mth.cos(a1) * r, 0.02F, Mth.sin(a1) * r).setColor(low);
                out.addVertex(pose, Mth.cos(a1) * r, high, Mth.sin(a1) * r).setColor(top);
                out.addVertex(pose, Mth.cos(a0) * r, high, Mth.sin(a0) * r).setColor(top);
            }
        }
    }

    /** His last work, upright over the anvil. Each blow leaves it less red and more of a blade. */
    private void blade(FloorMark mark, float t, PoseStack poses, MultiBufferSource buffers) {
        float up = Mth.clamp(t / 24, 0, 1);
        poses.translate(0, -1.6 + 1.6 * up * (2 - up) + 0.06 * Mth.sin(t * 0.1F), 0);
        poses.mulPose(Axis.YP.rotationDegrees(t * 1.6F));
        // The model lies along its own z, away from the hand: this stands it on its hilt.
        poses.mulPose(Axis.XP.rotationDegrees(-90));
        poses.scale(1, -1, -1);
        halo(t, mark.done(), poses, buffers);
        blade.resetPose();
        blade.setPos(0, 0, 0);
        blade.visible = true;
        blade.render(poses, buffers.getBuffer(RenderType.entityCutoutNoCull(VhalRenderer.BODY)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY);
        float hot = 1 - 0.75F * mark.done();
        int c = Mth.floor(255 * hot);
        blade.render(poses, buffers.getBuffer(RenderType.eyes(VhalRenderer.texture("glow_3"))), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, c, c, c));
    }
}
