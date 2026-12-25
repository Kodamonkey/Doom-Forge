package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.sorcery.client.EnergyShapes.Part;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What Convergence looks like, in the hand and in flight, centred on the pose. */
public final class ConvergenceLook {
    public static final int BLUE = 0x2F7BFF;
    public static final int RED = 0xFF2F3C;
    public static final int VIOLET = 0x8A3CFF;
    public static final int LILAC = 0xE3C8FF;
    private static final int DEEP = 0x2C0673;
    private static final int MAGENTA = 0xF050FF;
    /** Ticks between one set of lightning arcs and the next. */
    private static final int ARC_TICKS = 2;
    private static final int CURRENTS = 3;
    /** Blocks between the camera and its surface from which it is seen whole. */
    private static final float CLEAR_OF_EYES = 3;

    private ConvergenceLook() {
    }

    /** One of the two lights before they fuse. */
    public static void light(PoseStack poses, MultiBufferSource buffers, int rgb, float radius, float strength) {
        EnergyShapes.halo(poses, buffers, rgb, radius * 3.2F, 0.7F * strength);
        EnergyShapes.sphere(poses, buffers, EnergyShapes.BODY, rgb, radius, 0.9F * strength, 0.7F * strength);
        EnergyShapes.halo(poses, buffers, 0xFFFFFF, radius * 0.9F, strength);
    }

    /**
     * The fused sphere.
     *
     * @param ring     how far its ring is open, from 0 (none) to 1
     * @param arcs     how many lightning arcs leave it
     * @param time     ticks, with their fraction
     * @param strength 1, or less to let the view through
     */
    public static void orb(PoseStack poses, MultiBufferSource buffers, float radius, float ring, int arcs, float time,
            float strength) {
        float beat = 1 + 0.05F * Mth.sin(time * 0.9F);
        EnergyShapes.halo(poses, buffers, VIOLET, radius * 2.6F * beat, 0.55F * strength);
        rings(poses, buffers, radius, ring, time, strength, Part.BEHIND);
        EnergyShapes.sphere(poses, buffers, EnergyShapes.BODY, DEEP, radius, 0.92F * strength, 0.75F * strength);
        EnergyShapes.sphere(poses, buffers, EnergyShapes.GLOW, VIOLET, radius, 0.12F * strength, strength);
        currents(poses, buffers, radius, time, strength);
        EnergyShapes.halo(poses, buffers, MAGENTA, radius * 0.85F * beat, 0.6F * strength);
        EnergyShapes.halo(poses, buffers, 0xFFFFFF, radius * 0.45F * beat, 0.95F * strength);
        EnergyShapes.corona(poses, buffers, LILAC, radius, radius * 0.22F * beat, 0.8F * strength);
        rings(poses, buffers, radius, ring, time, strength, Part.IN_FRONT);
        for (int i = 0; i < arcs; i++) {
            long seed = seed((long) (time / ARC_TICKS), i);
            RandomSource random = RandomSource.create(seed);
            Vec3 out = randomDirection(random);
            Vec3 bent = out.scale(1.35 + 0.35 * random.nextFloat()).add(randomDirection(random).scale(0.9));
            EnergyShapes.lightning(poses, buffers, MAGENTA, out.scale(radius * 0.95), bent.scale(radius), radius * 0.03F,
                    radius * 0.3F, strength, seed);
        }
    }

    /** Light that turns inside, each current at its own pace: it gives the ball its depth. */
    private static void currents(PoseStack poses, MultiBufferSource buffers, float radius, float time, float strength) {
        for (int i = 0; i < CURRENTS; i++) {
            float size = radius * (0.42F + 0.16F * i);
            poses.pushPose();
            poses.mulPose(Axis.ZP.rotationDegrees(i * 67));
            poses.mulPose(Axis.YP.rotationDegrees(time * (19 - 4 * i) * (i % 2 == 0 ? 1 : -1)));
            poses.mulPose(Axis.XP.rotationDegrees(52 + 9 * Mth.sin(time * 0.21F + i)));
            EnergyShapes.ring(poses, buffers, i % 2 == 0 ? MAGENTA : VIOLET, size, radius * 0.15F, 0.42F * strength,
                    Part.WHOLE);
            poses.popPose();
        }
    }

    private static void rings(PoseStack poses, MultiBufferSource buffers, float radius, float open, float time,
            float strength, Part part) {
        if (open <= 0) {
            return;
        }
        float size = radius * Mth.lerp(open, 0.9F, 1.55F);
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(time * 7));
        poses.mulPose(Axis.XP.rotationDegrees(68 + 14 * Mth.sin(time * 0.17F)));
        EnergyShapes.ring(poses, buffers, LILAC, size, radius * 0.16F, strength * open, part);
        poses.popPose();
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(40 - time * 11));
        poses.mulPose(Axis.XP.rotationDegrees(24 + 10 * Mth.cos(time * 0.13F)));
        EnergyShapes.ring(poses, buffers, MAGENTA, size * 0.85F, radius * 0.08F, 0.6F * strength * open, part);
        poses.popPose();
    }

    /** Neighbouring seeds give Minecraft's random almost the same first number: stirred, each arc goes its own way. */
    static long seed(long moment, int arc) {
        return HashCommon.mix(moment * 64 + arc);
    }

    /** Next to the camera it lets the view through: whoever launches it, or holds it off with Farness, must keep seeing. */
    static float nearFade(PoseStack poses, float radius) {
        float distance = poses.last().pose().transformPosition(new Vector3f()).length();
        return Mth.clamp((distance - radius) / CLEAR_OF_EYES, 0.05F, 1);
    }

    static Vec3 randomDirection(RandomSource random) {
        double y = random.nextDouble() * 2 - 1;
        double flat = Math.sqrt(1 - y * y);
        double angle = random.nextDouble() * Math.PI * 2;
        return new Vec3(flat * Math.cos(angle), y, flat * Math.sin(angle));
    }
}
