package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.ArcaneCut;
import dev.doomforge.sorcery.core.BoltMath;
import dev.doomforge.sorcery.core.EdgeTuning;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The cut of the Arcane Edge in flight: a crescent of green light with two fainter ones after it. */
final class ArcaneCutRenderer extends EntityRenderer<ArcaneCut> {
    static final int GREEN = 0x3DDC84;
    static final int DEEP_GREEN = 0x0B5A34;
    static final int PALE_GREEN = 0xC8FFE0;
    private static final int ECHOES = 2;
    private static final float FADE_TICKS = 2.5F;

    ArcaneCutRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ArcaneCut cut, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        Vec3 motion = cut.getDeltaMovement();
        EdgeTuning t = ServerConfig.sorcery().edge();
        float age = cut.tickCount + partialTick;
        float left = BoltMath.lifetimeTicks(t.cutRange(), t.cutSpeed()) - age;
        float strength = Mth.clamp(age / 1.5F, 0, 1) * Mth.clamp(left / FADE_TICKS, 0.15F, 1);
        float width = (float) t.cutHalfWidth() * Mth.lerp(Mth.clamp(age / 3, 0, 1), 0.7F, 1);
        if (motion.lengthSqr() > 1.0E-8) {
            EnergyQueue.draw(poses, buffers, (at, out) -> draw(at, out, motion, cut.roll(), width, strength, age));
        }
        super.render(cut, yaw, partialTick, poses, buffers, light);
    }

    private static void draw(PoseStack poses, MultiBufferSource buffers, Vec3 motion, float roll, float width,
            float strength, float age) {
        poses.pushPose();
        WorldEffects.face(poses, motion);
        poses.mulPose(Axis.ZP.rotationDegrees(-roll));
        for (int i = ECHOES; i >= 1; i--) {
            // Never behind the place it left from.
            float behind = Math.min(0.55F * i, age * (float) motion.length() * 0.5F);
            poses.pushPose();
            poses.translate(0, 0, -behind);
            EnergyShapes.crescent(poses, buffers, EnergyShapes.GLOW, GREEN, width * (1 - 0.12F * i), 0.9F, 0.5F, 0.08F,
                    strength * 0.4F / i);
            poses.popPose();
        }
        EnergyShapes.crescent(poses, buffers, EnergyShapes.BODY, DEEP_GREEN, width, 1, 0.75F, 0.2F, 0.85F * strength);
        EnergyShapes.crescent(poses, buffers, EnergyShapes.GLOW, GREEN, width, 1, 0.6F, 0.2F, strength);
        EnergyShapes.crescent(poses, buffers, EnergyShapes.GLOW, PALE_GREEN, width * 0.97F, 1, 0.14F, 0.05F, strength);
        poses.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(ArcaneCut cut) {
        return TextureAtlas.LOCATION_BLOCKS; // Never used: nothing here has a texture.
    }
}
