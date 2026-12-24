package dev.doomforge.anim.client;

import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.anim.core.ClipPlayback.Sample;
import dev.doomforge.anim.core.Joint;
import dev.doomforge.anim.core.Mode;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Minecraft's player model with elbows and knees, moved by the clip that player is playing. The parts of
 * the original are loose; here the torso carries the arms and the head, and the hips carry everything.
 */
public final class AnimatedPlayerModel extends PlayerModel<AbstractClientPlayer> {
    private final Limb rightArmLimb;
    private final Limb leftArmLimb;
    private final Limb rightLegLimb;
    private final Limb leftLegLimb;
    private final Limb rightSleeveLimb;
    private final Limb leftSleeveLimb;
    private final Limb rightPantsLimb;
    private final Limb leftPantsLimb;
    private final List<ModelPart> solidParts;

    /** The last player drawn was animated. The model is shared, and vanilla does not reset every field. */
    private boolean dirty;

    public AnimatedPlayerModel(ModelPart root, boolean slim) {
        super(JointedMesh.player(root, slim), slim);
        rightArmLimb = new Limb(rightArm);
        leftArmLimb = new Limb(leftArm);
        rightLegLimb = new Limb(rightLeg);
        leftLegLimb = new Limb(leftLeg);
        rightSleeveLimb = new Limb(rightSleeve);
        leftSleeveLimb = new Limb(leftSleeve);
        rightPantsLimb = new Limb(rightPants);
        leftPantsLimb = new Limb(leftPants);
        solidParts = List.of(head, body, rightArm, leftArm, rightLeg, leftLeg);
    }

    @Override
    public void setupAnim(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch) {
        if (dirty) {
            solidParts.forEach(ModelPart::resetPose);
            dirty = false;
        }
        super.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        rightArmLimb.bend(0, 0, 0);
        leftArmLimb.bend(0, 0, 0);
        rightLegLimb.bend(0, 0, 0);
        leftLegLimb.bend(0, 0, 0);
        boolean bareArm = ageInTicks == 0 && limbSwing == 0 && limbSwingAmount == 0 && netHeadYaw == 0 && headPitch == 0;
        if (!bareArm) { // else Minecraft is drawing the arm in first person
            Playing playing = PlayerAnimations.get(player.getId()).orElse(null);
            if (playing != null) {
                double now = AnimClock.ticks() + (double) Mth.clamp(ageInTicks - player.tickCount, 0.0F, 1.0F);
                applyClip(playing, player.getMainArm() == HumanoidArm.LEFT, now, limbSwingAmount);
                dirty = true;
            }
        }
        dressUp();
    }

    private void applyClip(Playing playing, boolean leftHanded, double now, float walk) {
        // Clips are drawn for right-handed players; the others, and the off hand, get them in a mirror.
        boolean mirror = leftHanded != playing.offHand();
        float legs = playing.clip().clip().layer().legWeight(walk);
        turn(head, sample(playing, Part.HEAD, mirror, now, 1));
        turn(rightArm, sample(playing, Part.RIGHT_ARM, mirror, now, 1));
        turn(leftArm, sample(playing, Part.LEFT_ARM, mirror, now, 1));
        turn(rightLeg, sample(playing, Part.RIGHT_LEG, mirror, now, legs));
        turn(leftLeg, sample(playing, Part.LEFT_LEG, mirror, now, legs));
        bend(rightArmLimb, sample(playing, Part.RIGHT_FOREARM, mirror, now, 1));
        bend(leftArmLimb, sample(playing, Part.LEFT_FOREARM, mirror, now, 1));
        bend(rightLegLimb, sample(playing, Part.RIGHT_SHIN, mirror, now, legs));
        bend(leftLegLimb, sample(playing, Part.LEFT_SHIN, mirror, now, legs));

        // Where the legs meet the torso, crouching or not.
        float waistY = rightLeg.y;
        float waistZ = rightLeg.z;
        Sample lean = sample(playing, Part.BODY, mirror, now, 1);
        if (lean != null) {
            Rot by = rot(lean);
            PartPose p = lean.pose();
            float w = lean.weight();
            for (ModelPart part : List.of(body, rightArm, leftArm)) {
                put(part, joint(part).carried(by, 0, waistY, waistZ).shifted(p.offX() * w, p.offY() * w, p.offZ() * w));
            }
            put(head, joint(head).moved(by, 0, waistY, waistZ).shifted(p.offX() * w, p.offY() * w, p.offZ() * w));
        }
        Sample whole = sample(playing, Part.ROOT, mirror, now, legs);
        if (whole != null) {
            Rot by = rot(whole);
            PartPose p = whole.pose();
            float w = whole.weight();
            for (ModelPart part : solidParts) {
                put(part, joint(part).carried(by, 0, waistY, waistZ).shifted(p.offX() * w, p.offY() * w, p.offZ() * w));
            }
        }
    }

    /** The second skin layer goes where the first one went. */
    private void dressUp() {
        hat.copyFrom(head);
        jacket.copyFrom(body);
        rightSleeveLimb.copyFrom(rightArmLimb);
        leftSleeveLimb.copyFrom(leftArmLimb);
        rightPantsLimb.copyFrom(rightLegLimb);
        leftPantsLimb.copyFrom(leftLegLimb);
    }

    @Override
    public void copyPropertiesTo(HumanoidModel<AbstractClientPlayer> other) {
        super.copyPropertiesTo(other);
        if (other instanceof JointedArmorModel armor) {
            armor.rightArmLimb.copyFrom(rightArmLimb);
            armor.leftArmLimb.copyFrom(leftArmLimb);
            armor.rightLegLimb.copyFrom(rightLegLimb);
            armor.leftLegLimb.copyFrom(leftLegLimb);
        }
    }

    /** What is held hangs from the forearm. */
    @Override
    public void translateToHand(HumanoidArm side, PoseStack poses) {
        super.translateToHand(side, poses);
        ModelPart forearm = (side == HumanoidArm.RIGHT ? rightArmLimb : leftArmLimb).lower;
        forearm.translateAndRotate(poses);
        poses.translate(-forearm.x / 16.0F, -forearm.y / 16.0F, -forearm.z / 16.0F);
    }

    /** For stuck arrows: only the parts that hang from the root, since that is how Minecraft places them. */
    @Override
    public ModelPart getRandomModelPart(RandomSource random) {
        return solidParts.get(random.nextInt(solidParts.size()));
    }

    private static Sample sample(Playing playing, Part part, boolean mirror, double now, float share) {
        if (share <= 0) {
            return null;
        }
        return playing.clip().sample(mirror ? part.mirror() : part, now)
                .map(s -> new Sample(mirror ? s.pose().mirrored() : s.pose(), s.mode(), s.weight() * share))
                .orElse(null);
    }

    /** Offsets always add to where vanilla left the part, so that crouching keeps the arms on the body. */
    private static void turn(ModelPart part, Sample s) {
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

    private static void bend(Limb limb, Sample s) {
        if (s == null) {
            return;
        }
        ModelPart lower = limb.lower;
        float keep = s.mode() == Mode.SET ? 1 - s.weight() : 1;
        float w = s.weight() * Mth.DEG_TO_RAD;
        limb.bend(lower.xRot * keep + s.pose().rotX() * w, lower.yRot * keep + s.pose().rotY() * w,
                lower.zRot * keep + s.pose().rotZ() * w);
    }

    private static Rot rot(Sample s) {
        float w = s.weight();
        return Rot.ofDegrees(s.pose().rotX() * w, s.pose().rotY() * w, s.pose().rotZ() * w);
    }

    private static Joint joint(ModelPart part) {
        return new Joint(part.x, part.y, part.z, Rot.ofRadians(part.xRot, part.yRot, part.zRot));
    }

    private static void put(ModelPart part, Joint joint) {
        float[] angles = joint.rot().angles();
        part.setPos(joint.x(), joint.y(), joint.z());
        part.setRotation(angles[0], angles[1], angles[2]);
    }
}
