package dev.doomforge.bestiary.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.bestiary.LanternWraith;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Also draws the thread of light from its lantern to whoever it protects, and the seal over their head. */
final class WraithRenderer extends CreatureRenderer<LanternWraith, LanternWraithModel> {
    private static final RenderType THREAD = RenderType.entityTranslucentEmissive(texture("wraith_thread"));
    private static final RenderType SEAL = RenderType.entityTranslucentEmissive(texture("wraith_seal"));
    private static final int PIECES = 12;
    private static final float HALF_WIDTH = 0.11f;
    /** Blocks one drawing of the thread covers, and how fast it runs towards the ally. */
    private static final float DRAWING = 1.6f;
    private static final float RUNS = 0.09f;
    private static final float SCALE = 0.92f;

    /** From the camera to the light, as the model was last drawn. */
    private final Vector3f light = new Vector3f();

    WraithRenderer(EntityRendererProvider.Context context) {
        super(context, new LanternWraithModel(context.bakeLayer(BestiaryClient.LANTERN_WRAITH)), "lantern_wraith", 0.35f);
        addLayer(new RenderLayer<LanternWraith, LanternWraithModel>((RenderLayerParent<LanternWraith, LanternWraithModel>) this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int packed, LanternWraith entity, float swing,
                    float amount, float partialTick, float age, float headYaw, float headPitch) {
                pose.pushPose();
                getParentModel().toLight(pose);
                pose.last().pose().transformPosition(light.set(0, 0, 0));
                pose.popPose();
            }
        });
    }

    @Override
    protected void scale(LanternWraith entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    /** The thread is seen even if the wraith is not. */
    @Override
    public boolean shouldRender(LanternWraith entity, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(entity, frustum, x, y, z)) {
            return true;
        }
        LivingEntity ally = entity.ally();
        return ally != null && frustum.isVisible(ally.getBoundingBoxForCulling().minmax(entity.getBoundingBoxForCulling()));
    }

    @Override
    public void render(LanternWraith entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packed) {
        super.render(entity, yaw, partialTick, pose, buffers, packed);
        LivingEntity ally = entity.ally();
        if (ally == null || !entity.isAlive()) {
            return;
        }
        Vec3 camera = entityRenderDispatcher.camera.getPosition();
        Vec3 at = ally.getPosition(partialTick).subtract(camera);
        float age = entity.tickCount + partialTick;
        thread(buffers.getBuffer(THREAD), light, at.add(0, ally.getBbHeight() * 0.6, 0).toVector3f(), age);
        Vector3f over = at.add(0, ally.getBbHeight() + 0.55 + Mth.sin(age * 0.12f) * 0.05, 0).toVector3f();
        float size = 0.32f + 0.02f * Mth.sin(age * 0.3f);
        Billboard.draw(buffers.getBuffer(SEAL), over, entityRenderDispatcher.cameraOrientation(), size, 0, -1);
    }

    /** A ribbon that always shows its face, hanging a little, with its light running towards the ally. */
    private static void thread(VertexConsumer out, Vector3f from, Vector3f to, float age) {
        float length = from.distance(to);
        float sag = 0.05f * length;
        Vector3f here = new Vector3f();
        Vector3f before = new Vector3f(from);
        Vector3f side = new Vector3f();
        Vector3f sideBefore = new Vector3f();
        float shine = 0.85f + 0.15f * Mth.sin(age * 0.35f);
        int colour = (int) (shine * 255) << 24 | 0xFFFFFF;
        for (int i = 1; i <= PIECES; i++) {
            float f = (float) i / PIECES;
            from.lerp(to, f, here);
            here.y -= sag * 4 * f * (1 - f) + Mth.sin(f * 9 - age * 0.25f) * 0.04f * Mth.sin(f * Mth.PI);
            side.set(here).sub(before).cross(here).normalize(HALF_WIDTH);
            if (i == 1) {
                sideBefore.set(side);
            }
            float u0 = (f - 1f / PIECES) * length / DRAWING - age * RUNS;
            float u1 = f * length / DRAWING - age * RUNS;
            corner(out, before, sideBefore, 1, u0, 0, colour);
            corner(out, before, sideBefore, -1, u0, 1, colour);
            corner(out, here, side, -1, u1, 1, colour);
            corner(out, here, side, 1, u1, 0, colour);
            before.set(here);
            sideBefore.set(side);
        }
    }

    private static void corner(VertexConsumer out, Vector3f at, Vector3f side, float way, float u, float v, int colour) {
        out.addVertex(at.x + side.x * way, at.y + side.y * way, at.z + side.z * way).setColor(colour).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }
}
