package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.anim.core.ClipPlayback.Sample;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.core.ConvergenceMath;
import dev.doomforge.sorcery.core.ConvergenceMath.Phase;
import dev.doomforge.sorcery.core.ConvergenceTuning;
import dev.doomforge.sorcery.core.Spell;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What is being charged, at the hand of any player seen from outside: the bolt in green; Convergence blue, red, and both in one. */
final class ConvergenceHandLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** From the shoulder to just past the fingers, in blocks. */
    private static final float FINGERTIPS = 0.72F;
    private static final float LIGHT_RADIUS = 0.055F;
    private static final float APART = 0.11F;
    /** Share of the wait in which the lights turn around each other and join. */
    private static final float JOINING = 0.3F;
    private static final int BOLT = 0x3DDC84;
    private static final int BOLT_DEEP = 0x0B5A34;
    /** Ticks after which it is no longer known where the hand is: nobody draws it from inside. */
    private static final int SEEN = 5;

    /** Of the one who plays, as they were last drawn: from their feet to their fingers, and when. */
    private static Vec3 fingers = Vec3.ZERO;
    private static long drawnAt = -100;

    ConvergenceHandLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    /** Where the hand of the one who plays is seen from outside, or null if it is not. */
    @Nullable
    static Vec3 hand(LocalPlayer player) {
        return AnimClock.ticks() - drawnAt > SEEN || Minecraft.getInstance().options.getCameraType().isFirstPerson() ? null
                : player.position().add(fingers);
    }

    @Override
    public void render(PoseStack poses, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float headYaw, float headPitch) {
        PlayerAnimations.Playing playing = PlayerAnimations.gesture(player.getId())
                .filter(p -> p.id().equals(SpellClips.charge(Spell.CONVERGENCE)) || p.id().equals(SpellClips.charge(Spell.BOLT)))
                .orElse(null);
        if (playing == null) {
            return;
        }
        boolean bolt = playing.id().equals(SpellClips.charge(Spell.BOLT));
        double now = AnimClock.ticks() + (double) partialTick;
        float held = playing.clip().elapsedTicks(now);
        // As strong as the hand seen from inside, which does not fade in again after a dash.
        float strength = playing.clip().sampleFirstPerson(FpPart.RIGHT_ARM, now).map(Sample::weight).orElse(0.0F);
        HumanoidArm arm = playing.offHand() ? player.getMainArm().getOpposite() : player.getMainArm();
        poses.pushPose();
        getParentModel().translateToHand(arm, poses);
        poses.translate(arm == HumanoidArm.RIGHT ? -0.0625F : 0.0625F, FINGERTIPS, 0);
        if (player instanceof LocalPlayer) {
            Vector3f at = poses.last().pose().transformPosition(new Vector3f());
            fingers = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().add(at.x, at.y, at.z)
                    .subtract(player.getPosition(partialTick));
            drawnAt = AnimClock.ticks();
        }
        EnergyQueue.draw(poses, buffers, (at, out) -> {
            if (bolt) {
                bolt(at, out, held, strength);
            } else {
                charge(at, out, held, strength, ServerConfig.sorcery().convergence());
            }
        });
        poses.popPose();
    }

    private static void bolt(PoseStack poses, MultiBufferSource buffers, float held, float strength) {
        float full = Math.max(1, ServerConfig.sorcery().boltChargeTicks());
        float radius = (0.04F + 0.06F * Mth.clamp(held / full, 0, 1)) * Mth.clamp(held / 3, 0, 1);
        if (radius <= 0) {
            return;
        }
        poses.translate(0, radius, 0);
        EnergyShapes.halo(poses, buffers, BOLT, radius * 2.6F, 0.55F * strength);
        EnergyShapes.sphere(poses, buffers, EnergyShapes.BODY, BOLT_DEEP, radius, 0.92F * strength, 0.75F * strength);
        EnergyShapes.sphere(poses, buffers, EnergyShapes.GLOW, BOLT, radius, 0.15F * strength, strength);
        EnergyShapes.halo(poses, buffers, 0xFFFFFF, radius * 0.6F, 0.9F * strength);
    }

    private static void charge(PoseStack poses, MultiBufferSource buffers, float held, float strength,
            ConvergenceTuning t) {
        if (held >= t.fuseTicks()) {
            // Born with a flash, then it grows with its power.
            float born = Mth.clamp((held - t.fuseTicks()) / 4, 0, 1);
            float power = t.fullTicks() > t.fuseTicks()
                    ? Mth.clamp((held - t.fuseTicks()) / (t.fullTicks() - t.fuseTicks()), 0, 1) : 1;
            float radius = (0.09F + 0.09F * power) * strength;
            poses.translate(0, 0.02F + radius, 0);
            EnergyShapes.halo(poses, buffers, 0xFFFFFF, 0.8F * born + 0.1F, (1 - born) * strength);
            ConvergenceLook.orb(poses, buffers, radius, power, 2 + Math.round(2 * power), held, strength);
            return;
        }
        float join = Mth.clamp((held / t.fuseTicks() - (1 - JOINING)) / JOINING, 0, 1);
        float apart = APART * (1 - join * join);
        poses.mulPose(Axis.YP.rotationDegrees(join * join * 540));
        light(poses, buffers, ConvergenceLook.BLUE, apart, held, strength);
        if (ConvergenceMath.phase((int) held, t) == Phase.SECOND_LIGHT) {
            light(poses, buffers, ConvergenceLook.RED, -apart, held - t.fuseTicks() / 2.0F, strength);
        }
    }

    /** Lights up in a few ticks, a bit too much at first. */
    private static void light(PoseStack poses, MultiBufferSource buffers, int rgb, float x, float age, float strength) {
        float grown = Mth.clamp(age / 3, 0, 1) + 0.6F * Mth.sin(Mth.clamp(age / 6, 0, 1) * Mth.PI);
        poses.pushPose();
        poses.translate(x, 0, 0);
        ConvergenceLook.light(poses, buffers, rgb, LIGHT_RADIUS * grown * (1 + 0.08F * Mth.sin(age)), strength);
        poses.popPose();
    }
}
