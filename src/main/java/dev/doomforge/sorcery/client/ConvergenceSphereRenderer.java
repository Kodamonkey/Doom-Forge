package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.sorcery.ConvergenceSphere;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Convergence in flight: the sphere and the wake of light it leaves. */
final class ConvergenceSphereRenderer extends EntityRenderer<ConvergenceSphere> {
    private static final int WAKE_PIECES = 9;
    /** Blocks of wake for each block of radius. */
    private static final float WAKE_LENGTH = 4.5F;
    private static final int RING_OPENS_TICKS = 6;

    ConvergenceSphereRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ConvergenceSphere sphere, float yaw, float partialTick, PoseStack poses,
            MultiBufferSource buffers, int light) {
        float age = sphere.tickCount + partialTick;
        // One tick behind, like its position: it is drawn between the last tick's place and this one's.
        float radius = sphere.radius(partialTick - 1);
        Vec3 motion = sphere.getDeltaMovement();
        EnergyQueue.draw(poses, buffers, (at, out) -> {
            wake(at, out, radius, motion, age);
            int arcs = 3 + Math.round(3 * sphere.power());
            ConvergenceLook.orb(at, out, radius, Mth.clamp(age / RING_OPENS_TICKS, 0, 1), arcs, age,
                    ConvergenceLook.nearFade(at, radius));
        });
        super.render(sphere, yaw, partialTick, poses, buffers, light);
    }

    /** A tail of its own colour with a bright thread in it, inside a mist of violet. */
    private static void wake(PoseStack poses, MultiBufferSource buffers, float radius, Vec3 motion, float age) {
        double speed = motion.length();
        if (speed < 1.0E-3) {
            return;
        }
        // Never longer than what it has flown.
        double length = Math.min(WAKE_LENGTH * radius, speed * Math.max(0, age - 1));
        Vec3 end = motion.scale(-length / speed);
        float clear = ConvergenceLook.nearFade(poses, radius);
        EnergyShapes.tail(poses, buffers, EnergyShapes.BODY, ConvergenceLook.VIOLET, end, radius, 0.8F * clear);
        EnergyShapes.tail(poses, buffers, EnergyShapes.GLOW, ConvergenceLook.LILAC, end.scale(0.8), radius * 0.4F,
                0.8F * clear);
        for (int i = WAKE_PIECES; i >= 1; i--) {
            float back = (float) i / WAKE_PIECES;
            Vec3 at = motion.scale(-length * back / speed);
            poses.pushPose();
            poses.translate(at.x, at.y, at.z);
            float fade = 1 - back;
            float size = radius * (0.35F + 0.9F * fade);
            EnergyShapes.halo(poses, buffers, i % 2 == 0 ? ConvergenceLook.VIOLET : 0xB02CFF, size * 1.5F,
                    0.4F * fade * ConvergenceLook.nearFade(poses, size));
            poses.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(ConvergenceSphere sphere) {
        return TextureAtlas.LOCATION_BLOCKS; // Never used: nothing here has a texture.
    }
}
