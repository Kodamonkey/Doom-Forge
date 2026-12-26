package dev.doomforge.wawi.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.sorcery.client.EnergyShapes;
import dev.doomforge.sorcery.client.WorldEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The cut of air that two blades throw: two slim crescents that cross, the one of the left hand ahead, and the wind that
 * closes behind them. Nothing in it is solid: what is behind can always be seen.
 */
public final class AirCutLook {
    private static final float LEFT_TILT = 24;
    private static final float RIGHT_TILT = -38;
    private static final int WISPS = 6;
    private static final float WISP_LENGTH = 1.5F;

    private AirCutLook() {
    }

    /**
     * @param poses     with its origin in the middle of the cut
     * @param way       where it flies to, of any length
     * @param halfWidth in blocks
     * @param flown     blocks since it left, so that nothing is drawn behind the hands
     * @param strength  0 to 1
     */
    public static void draw(PoseStack poses, MultiBufferSource buffers, Vec3 way, float halfWidth, float flown, float strength) {
        poses.pushPose();
        WorldEffects.face(poses, way);
        float open = Mth.clamp(flown / 1.5F, 0, 1);
        float width = halfWidth * (0.55F + 0.45F * open);
        for (int i = 0; i < WISPS; i++) {
            float angle = (i + 0.5F) * Mth.TWO_PI / WISPS + flown * 0.35F;
            float reach = width * (0.3F + 0.25F * (i % 3));
            float length = Math.min(WISP_LENGTH * (0.6F + 0.2F * (i % 3)), flown);
            poses.pushPose();
            poses.translate(Mth.cos(angle) * reach, Mth.sin(angle) * reach * 0.7F, -0.25F);
            EnergyShapes.tail(poses, buffers, EnergyShapes.GLOW, WawiLights.VIOLET, new Vec3(-Mth.cos(angle) * reach * 0.5, -Mth.sin(angle) * reach * 0.35, -length),
                    0.018F, 0.45F * strength);
            poses.popPose();
        }
        crescent(poses, buffers, RIGHT_TILT, width * 0.92F, -Math.min(0.4F, flown), 0.8F * strength);
        crescent(poses, buffers, LEFT_TILT, width, 0, strength);
        poses.popPose();
    }

    private static void crescent(PoseStack poses, MultiBufferSource buffers, float tilt, float width, float ahead, float strength) {
        poses.pushPose();
        poses.translate(0, 0, ahead);
        poses.mulPose(Axis.ZP.rotationDegrees(tilt));
        EnergyShapes.crescent(poses, buffers, EnergyShapes.BODY, WawiLights.VIOLET, width, 0.75F, 0.4F, 0.05F, 0.55F * strength);
        EnergyShapes.crescent(poses, buffers, EnergyShapes.GLOW, WawiLights.VIOLET, width, 0.75F, 0.3F, 0.05F, 0.7F * strength);
        EnergyShapes.crescent(poses, buffers, EnergyShapes.BODY, WawiLights.WHITE, width * 0.98F, 0.75F, 0.07F, 0.018F, strength);
        poses.popPose();
    }
}
