package dev.doomforge.anim.client;

import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.ClipPlayback.Sample;
import dev.doomforge.anim.core.Gait;
import dev.doomforge.anim.core.Joint;
import dev.doomforge.anim.core.Leg;
import dev.doomforge.anim.core.Mode;
import dev.doomforge.anim.core.Motion;
import dev.doomforge.anim.core.Part;
import dev.doomforge.anim.core.PartPose;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.twinblades.core.BladeReach;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Minecraft's player model with elbows and knees, that walks as {@link Gait} says and plays that player's clip. The parts of
 * the original are loose; here the torso carries the arms and the head, and the hips carry everything.
 */
public final class AnimatedPlayerModel extends PlayerModel<AbstractClientPlayer> {
    /** What Minecraft multiplies limbSwing by to swing arms and legs. */
    private static final float WALK_PHASE = 0.6662F;
    /** How much further apart than on a chair the knees go on the back of a horse. */
    private static final float ASTRIDE = 2.2F;
    /** Minecraft draws a crouching player two pixels lower, before it scales the model. */
    private static final float CROUCH_DRAWN_LOWER = 2 / 0.9375F;

    private final Limb rightArmLimb;
    private final Limb leftArmLimb;
    private final Limb rightLegLimb;
    private final Limb leftLegLimb;
    private final Limb rightSleeveLimb;
    private final Limb leftSleeveLimb;
    private final Limb rightPantsLimb;
    private final Limb leftPantsLimb;
    private final List<ModelPart> solidParts;
    /** How the clip turns what each hand holds, in radians. */
    private final Vector3f rightGrip = new Vector3f();
    private final Vector3f leftGrip = new Vector3f();

    /** The torso as Minecraft leaves it, before anything here moves it. */
    private Joint plainTorso = new Joint(0, 0, 0, Rot.ofDegrees(0, 0, 0));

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
        // Minecraft does not reset every field, and the model is shared by all players.
        solidParts.forEach(ModelPart::resetPose);
        super.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        rightArmLimb.bend(0, 0, 0);
        leftArmLimb.bend(0, 0, 0);
        rightLegLimb.bend(0, 0, 0);
        leftLegLimb.bend(0, 0, 0);
        rightGrip.zero();
        leftGrip.zero();
        plainTorso = joint(body);
        boolean bareArm = ageInTicks == 0 && limbSwing == 0 && limbSwingAmount == 0 && netHeadYaw == 0 && headPitch == 0;
        if (!bareArm) { // else Minecraft is drawing the arm in first person
            float partial = Mth.clamp(ageInTicks - player.tickCount, 0.0F, 1.0F);
            Motion.Now motion = BodyMotion.of(player, partial);
            boolean ownLegs = riding || specialPose(player);
            // Crouching or in the air, the legs already are where they should be.
            float walk = crouching ? 1 : Math.max(motion.speed(), motion.air());
            Pose pose = PlayerAnimations.get(player.getId()).map(playing -> Pose.at(AnimClock.ticks() + (double) partial,
                    playing, player.getMainArm() == HumanoidArm.LEFT, ownLegs, walk)).orElse(null);
            float waistY = rightLeg.y;
            float waistZ = rightLeg.z;
            if (riding) {
                sit(player);
            } else if (!ownLegs) {
                walk(player, limbSwing * WALK_PHASE, limbSwingAmount, ageInTicks, motion, pose);
            }
            if (pose != null && crouching) {
                standUp(pose.weight(Part.ROOT));
                applyClip(pose, rightLeg.y, rightLeg.z);
            } else if (pose != null) {
                applyClip(pose, waistY, waistZ);
            }
        }
        dressUp();
    }

    /** Swimming, gliding, asleep or spinning with a trident: Minecraft has its own way for the whole body. */
    private boolean specialPose(AbstractClientPlayer player) {
        return swimAmount > 0 || player.isFallFlying() || player.isSleeping() || player.isAutoSpinAttack();
    }

    /** Knees over the edge of the seat; on the floor of a boat or a cart, drawn up. */
    private void sit(AbstractClientPlayer player) {
        boolean floor = player.getVehicle() instanceof VehicleEntity;
        Leg leg = floor ? Gait.ON_THE_FLOOR : Gait.ON_A_SEAT;
        rightLeg.xRot = leftLeg.xRot = leg.thighX() * Mth.DEG_TO_RAD;
        if (player.getVehicle() instanceof LivingEntity) { // astride
            rightLeg.yRot *= ASTRIDE;
            leftLeg.yRot *= ASTRIDE;
        }
        fold(rightLegLimb, leg.shin());
        fold(leftLegLimb, leg.shin());
        if (armsAreFree(player)) {
            fold(rightArmLimb, -Gait.SEATED_ELBOW);
            fold(leftArmLimb, -Gait.SEATED_ELBOW);
        }
    }

    private void walk(AbstractClientPlayer player, float phase, float amount, float age, Motion.Now motion, Pose pose) {
        Gait gait = Gait.of(phase, amount, crouching, age, motion);
        float waistY = rightLeg.y;
        float waistZ = rightLeg.z;
        if (crouching) {
            rightLeg.z += Gait.CROUCHED_BACK;
            leftLeg.z += Gait.CROUCHED_BACK;
        }
        step(rightLegLimb, gait.right());
        step(leftLegLimb, gait.left());
        if (armsAreFree(player)) {
            // What Minecraft swung the arms, to take a part of it back.
            float swing = Mth.cos(phase) * amount * (1 - gait.armSwing());
            rightArm.xRot += swing * (rightArmPose == ArmPose.ITEM ? 0.5F : 1);
            leftArm.xRot -= swing * (leftArmPose == ArmPose.ITEM ? 0.5F : 1);
            rightArm.zRot += gait.armsOut() * Mth.DEG_TO_RAD;
            leftArm.zRot -= gait.armsOut() * Mth.DEG_TO_RAD;
            // The arm that strikes or digs stretches.
            float strike = 1 - Mth.sin(attackTime * Mth.PI);
            boolean rightStrikes = (player.getMainArm() == HumanoidArm.RIGHT)
                    == (player.swingingArm != InteractionHand.OFF_HAND);
            fold(rightArmLimb, -gait.rightElbow() * (rightStrikes ? strike : 1));
            fold(leftArmLimb, -gait.leftElbow() * (rightStrikes ? 1 : strike));
            float free = 1 - (pose == null ? 0 : pose.weight(Part.BODY));
            carryTorso(Rot.ofDegrees(gait.lean() * free, gait.twist() * free, 0), waistY, waistZ);
        }
        float free = 1 - (pose == null ? 0 : pose.weight(Part.ROOT));
        for (ModelPart part : solidParts) {
            part.y += gait.drop() * free;
        }
    }

    /** Neither aiming, blocking, eating nor holding something with both hands. */
    private boolean armsAreFree(AbstractClientPlayer player) {
        return !player.isUsingItem() && isPlain(rightArmPose) && isPlain(leftArmPose);
    }

    private static boolean isPlain(ArmPose pose) {
        return pose == ArmPose.EMPTY || pose == ArmPose.ITEM;
    }

    /** Out of Minecraft's crouch, as far as a clip that is drawn from a standing body owns this one. */
    private void standUp(float share) {
        if (share <= 0) {
            return;
        }
        for (ModelPart part : solidParts) {
            var place = part.getInitialPose();
            part.x = Mth.lerp(share, part.x, place.x);
            part.y = Mth.lerp(share, part.y, place.y - CROUCH_DRAWN_LOWER);
            part.z = Mth.lerp(share, part.z, place.z);
        }
        body.xRot = Mth.lerp(share, body.xRot, 0);
    }

    private void applyClip(Pose pose, float waistY, float waistZ) {
        turn(head, pose.of(Part.HEAD));
        turn(rightArm, pose.of(Part.RIGHT_ARM));
        turn(leftArm, pose.of(Part.LEFT_ARM));
        turn(rightLeg, pose.of(Part.RIGHT_LEG));
        turn(leftLeg, pose.of(Part.LEFT_LEG));
        bend(rightArmLimb, pose.of(Part.RIGHT_FOREARM));
        bend(leftArmLimb, pose.of(Part.LEFT_FOREARM));
        bend(rightLegLimb, pose.of(Part.RIGHT_SHIN));
        bend(leftLegLimb, pose.of(Part.LEFT_SHIN));
        grip(rightGrip, pose.of(Part.RIGHT_ITEM));
        grip(leftGrip, pose.of(Part.LEFT_ITEM));

        Sample lean = pose.of(Part.BODY);
        if (lean != null) {
            carryTorso(rot(lean), waistY, waistZ);
            for (ModelPart part : List.of(body, rightArm, leftArm, head)) {
                shift(part, lean);
            }
        }
        Sample whole = pose.of(Part.ROOT);
        if (whole != null) {
            Rot by = rot(whole);
            for (ModelPart part : solidParts) {
                Joint at = joint(part);
                // The head goes with the hips but keeps looking where the player does.
                put(part, part == head ? at.moved(by, 0, waistY, waistZ) : at.carried(by, 0, waistY, waistZ));
                shift(part, whole);
            }
        }
    }

    private void carryTorso(Rot by, float waistY, float waistZ) {
        for (ModelPart part : List.of(body, rightArm, leftArm)) {
            put(part, joint(part).carried(by, 0, waistY, waistZ));
        }
        put(head, joint(head).moved(by, 0, waistY, waistZ));
    }

    /** For what is drawn on the back in a fixed place: a cape, wings. */
    public void followTorso(PoseStack poses) {
        body.translateAndRotate(poses);
        float[] plain = plainTorso.rot().angles();
        poses.mulPose(new Quaternionf().rotationZYX(plain[2], plain[1], plain[0]).conjugate());
        poses.translate(-plainTorso.x() / 16.0F, -plainTorso.y() / 16.0F, -plainTorso.z() / 16.0F);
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

    /** What is held hangs from the forearm and turns in the fist. */
    @Override
    public void translateToHand(HumanoidArm side, PoseStack poses) {
        super.translateToHand(side, poses);
        ModelPart forearm = (side == HumanoidArm.RIGHT ? rightArmLimb : leftArmLimb).lower;
        forearm.translateAndRotate(poses);
        Vector3f grip = side == HumanoidArm.RIGHT ? rightGrip : leftGrip;
        if (grip.lengthSquared() > 0) {
            float fist = (float) BladeReach.FIST / 16.0F;
            poses.translate(0, fist, 0);
            poses.mulPose(new Quaternionf().rotationZYX(grip.z, grip.y, grip.x));
            poses.translate(0, -fist, 0);
        }
        poses.translate(-forearm.x / 16.0F, -forearm.y / 16.0F, -forearm.z / 16.0F);
    }

    /** For stuck arrows: only the parts that hang from the root, since that is how Minecraft places them. */
    @Override
    public ModelPart getRandomModelPart(RandomSource random) {
        return solidParts.get(random.nextInt(solidParts.size()));
    }

    /** The clip a player is playing, at this moment and on the right side of the body. */
    private record Pose(Playing playing, boolean mirror, double now, float legs) {
        /**
         * @param ownLegs the body sits or lies: the clip has no say in the legs
         * @param walk    how much the legs are needed for walking, as in {@link ClipPlayback#legShare}
         */
        static Pose at(double now, Playing playing, boolean leftHanded, boolean ownLegs, float walk) {
            // Clips are drawn for right-handed players; the others, and the off hand, get them in a mirror.
            return new Pose(playing, leftHanded != playing.offHand(), now,
                    ownLegs ? 0 : playing.clip().legShare(now, walk));
        }

        Sample of(Part part) {
            float share = switch (part) {
                case ROOT, RIGHT_LEG, LEFT_LEG, RIGHT_SHIN, LEFT_SHIN -> legs;
                default -> 1;
            };
            return share <= 0 ? null : playing.clip().sample(mirror ? part.mirror() : part, now)
                    .map(s -> new Sample(mirror ? s.pose().mirrored() : s.pose(), s.mode(), s.weight() * share))
                    .orElse(null);
        }

        float weight(Part part) {
            Sample s = of(part);
            return s == null ? 0 : s.weight();
        }
    }

    private static void step(Limb limb, Leg leg) {
        limb.part.xRot = leg.thighX() * Mth.DEG_TO_RAD;
        limb.part.zRot = leg.thighZ() * Mth.DEG_TO_RAD;
        fold(limb, leg.shin());
    }

    private static void fold(Limb limb, float degrees) {
        limb.bend(degrees * Mth.DEG_TO_RAD, 0, 0);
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
        shift(part, s);
    }

    private static void shift(ModelPart part, Sample s) {
        part.x += s.pose().offX() * s.weight();
        part.y += s.pose().offY() * s.weight();
        part.z += s.pose().offZ() * s.weight();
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

    private static void grip(Vector3f grip, Sample s) {
        if (s != null) {
            grip.set(s.pose().rotX(), s.pose().rotY(), s.pose().rotZ()).mul(s.weight() * Mth.DEG_TO_RAD);
        }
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
