package dev.doomforge.lesson.client;

import dev.doomforge.anim.core.Leg;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.client.PosesBlows;
import dev.doomforge.foe.client.StruckPause;
import dev.doomforge.lesson.Mould;
import dev.doomforge.rival.core.BodyPose;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** Moves the Mould, which never takes a step. */
final class MouldModel extends HierarchicalModel<Mould> implements PosesBlows {
    /** From the hips to the ground, in pixels, and what a leg stretches at most. */
    private static final float HIP = 12;
    private static final double REACH = 11.85;
    private static final float TURNS = 720;

    private final ModelPart root;
    private final ModelPart hips;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    private final ModelPart leftArm;
    private final ModelPart leftForearm;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;
    private final ModelPart skirtFront;
    private final ModelPart skirtBack;
    private final ModelPart weapon;
    private final List<ModelPart> joints;

    MouldModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        torso = hips.getChild("torso");
        head = torso.getChild("head");
        rightArm = torso.getChild("right_arm");
        rightForearm = rightArm.getChild("right_forearm");
        leftArm = torso.getChild("left_arm");
        leftForearm = leftArm.getChild("left_forearm");
        rightLeg = hips.getChild("right_leg");
        rightShin = rightLeg.getChild("right_shin");
        leftLeg = hips.getChild("left_leg");
        leftShin = leftLeg.getChild("left_shin");
        skirtFront = hips.getChild("skirt_front");
        skirtBack = hips.getChild("skirt_back");
        weapon = rightForearm.getChild("weapon");
        joints = root.getAllParts().toList();
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Beside its head, on the side of the sword. */
    @Nullable
    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return new Vector3f(0.75F, entity.getBbHeight() - 0.2F, 0);
    }

    @Override
    public void setupAnim(Mould entity, float limbSwing, float amount, float age, float yaw, float pitch) {
        joints.forEach(ModelPart::resetPose);
        float onTime = age - entity.tickCount;
        float partial = StruckPause.partial(entity, onTime);
        int behind = Mth.ceil(Math.max(0, -partial));
        float greeting = entity.greeting(onTime);
        boolean greets = greeting >= 0 && greeting < Mould.WRIST_TICKS;
        BodyPose pose = entity.body.towards(greets ? MouldPoses.MOULD_GREETS : MouldPoses.MOULD_READY, entity.tickCount - behind, partial + behind);
        FoeMove move = FoeMove.of(entity);
        float busy = 0;
        if (move != null && move.staggered()) {
            busy = move.slumped(entity, partial);
            pose = BodyPose.lerp(pose, MouldPoses.MOULD_STAGGERED, busy);
        } else if (move != null) {
            MouldPoses.Strike strike = MouldPoses.of(move.id());
            float struck = move.struck(entity, partial);
            float raised = move.raised(entity, partial);
            busy = Math.min(1, Math.max(raised, struck));
            pose = BodyPose.lerp(BodyPose.lerp(pose, strike.raised(), raised), strike.struck(), struck);
        }
        pose = entity.body.settle(pose, move, age - (onTime - partial));
        apply(pose, Mth.sin(age * 0.07F) * (1 - busy), yaw, pitch);
        if (greets) {
            // Two turns of the wrist, slower at both ends.
            float t = Mth.clamp((greeting - 6) / (Mould.WRIST_TICKS - 12), 0, 1);
            turn(weapon, TURNS * t * t * (3 - 2 * t), 0, 0);
        }
    }

    private void apply(BodyPose pose, float breath, float yaw, float pitch) {
        BodyPose.Feet feet = pose.feet();
        hips.y = HIP + feet.drop();
        double down = HIP - feet.drop();
        float side = leftLeg.x;
        leg(rightLeg, rightShin, Leg.standing(feet.right(), side - feet.apart(), down, REACH));
        leg(leftLeg, leftShin, Leg.standing(feet.left(), feet.apart() - side, down, REACH));
        turn(skirtFront, Math.min(-2, Math.min(rightLeg.xRot, leftLeg.xRot) * Mth.RAD_TO_DEG * 0.85F), 0, 0);
        turn(skirtBack, Math.max(3, Math.max(rightLeg.xRot, leftLeg.xRot) * Mth.RAD_TO_DEG * 0.8F), 0, 0);

        BodyPose.Trunk trunk = pose.trunk();
        float lean = trunk.lean() + breath;
        turn(torso, lean, trunk.twist(), trunk.side());
        turn(head, pitch + trunk.nod() - lean, yaw - trunk.twist(), -trunk.side());
        arm(rightArm, rightForearm, pose.right(), breath);
        arm(leftArm, leftForearm, pose.left(), -breath);
        turn(weapon, pose.blade().x(), pose.blade().y(), pose.blade().z());
    }

    private static void leg(ModelPart thigh, ModelPart shin, Leg leg) {
        turn(thigh, leg.thighX(), 0, leg.thighZ());
        turn(shin, leg.shin(), 0, 0);
    }

    private static void arm(ModelPart upper, ModelPart forearm, BodyPose.Arm arm, float out) {
        turn(upper, arm.x(), arm.y(), arm.z() + out);
        turn(forearm, -arm.elbow(), 0, 0);
    }

    /** Degrees, on top of what the shape already turned it. */
    private static void turn(ModelPart part, float x, float y, float z) {
        part.xRot += x * Mth.DEG_TO_RAD;
        part.yRot += y * Mth.DEG_TO_RAD;
        part.zRot += z * Mth.DEG_TO_RAD;
    }
}
