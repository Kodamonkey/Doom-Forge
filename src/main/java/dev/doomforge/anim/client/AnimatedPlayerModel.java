package dev.doomforge.anim.client;

import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.ClipPlayback.Sample;
import dev.doomforge.anim.core.Mode;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Minecraft's player model, plus the clip that player is playing on the upper body. */
public final class AnimatedPlayerModel extends PlayerModel<AbstractClientPlayer> {
    /** Distance from the spine to each shoulder, in pixels. */
    private static final float SHOULDER = 5.0F;

    /** The last player drawn was animated. The model is shared, and vanilla does not reset every field. */
    private boolean dirty;

    public AnimatedPlayerModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch) {
        if (dirty) {
            head.resetPose();
            hat.resetPose();
            body.resetPose();
            rightArm.resetPose();
            leftArm.resetPose();
            dirty = false;
        }
        super.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        if (ageInTicks == 0 && limbSwing == 0 && limbSwingAmount == 0 && netHeadYaw == 0 && headPitch == 0) {
            return; // Minecraft drawing the bare arm in first person.
        }
        ClipPlayback playing = PlayerAnimations.get(player.getId()).orElse(null);
        if (playing == null) {
            return;
        }
        double now = AnimClock.ticks() + (double) Mth.clamp(ageInTicks - player.tickCount, 0.0F, 1.0F);
        boolean mirror = player.getMainArm() == HumanoidArm.LEFT;

        apply(head, sample(playing, Part.HEAD, mirror, now));
        float yawBefore = body.yRot;
        apply(body, sample(playing, Part.BODY, mirror, now));
        float turn = body.yRot - yawBefore;
        Sample right = sample(playing, Part.RIGHT_ARM, mirror, now);
        Sample left = sample(playing, Part.LEFT_ARM, mirror, now);
        if (turn != 0) {
            // The arms are not children of the body: carry the shoulders along, as vanilla's own swing does.
            rightArm.x = -Mth.cos(body.yRot) * SHOULDER;
            rightArm.z = Mth.sin(body.yRot) * SHOULDER;
            leftArm.x = Mth.cos(body.yRot) * SHOULDER;
            leftArm.z = -Mth.sin(body.yRot) * SHOULDER;
        }
        apply(rightArm, right);
        apply(leftArm, left);
        rightArm.yRot += turn;
        leftArm.yRot += turn;

        hat.copyFrom(head);
        jacket.copyFrom(body);
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
        dirty = true;
    }

    /** Clips are drawn for right-handed players; the others get them in a mirror. */
    private static Sample sample(ClipPlayback playing, Part part, boolean mirror, double now) {
        return playing.sample(mirror ? part.mirror() : part, now)
                .map(s -> mirror ? new Sample(s.pose().mirrored(), s.mode(), s.weight()) : s).orElse(null);
    }

    /** Offsets always add to where vanilla left the part, so that crouching keeps the arms on the body. */
    private static void apply(ModelPart part, Sample s) {
        if (s == null) {
            return;
        }
        PartPose pose = s.pose();
        float w = s.weight();
        float x = pose.rotX() * Mth.DEG_TO_RAD;
        float y = pose.rotY() * Mth.DEG_TO_RAD;
        float z = pose.rotZ() * Mth.DEG_TO_RAD;
        if (s.mode() == Mode.SET) {
            part.xRot = Mth.lerp(w, part.xRot, x);
            part.yRot = Mth.lerp(w, part.yRot, y);
            part.zRot = Mth.lerp(w, part.zRot, z);
        } else {
            part.xRot += x * w;
            part.yRot += y * w;
            part.zRot += z * w;
        }
        part.x += pose.offX() * w;
        part.y += pose.offY() * w;
        part.z += pose.offZ() * w;
    }
}
