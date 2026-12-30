package dev.doomforge.folk.client;

import dev.doomforge.anim.core.Gait;
import dev.doomforge.anim.core.Leg;
import dev.doomforge.anim.core.Motion;
import dev.doomforge.folk.Neighbour;
import dev.doomforge.folk.core.Gesture;
import dev.doomforge.rival.core.BodyPose;
import java.util.List;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Moves the joints that every neighbour has: it walks as the player does and does what {@link FolkPoses} says. Their things are of each one. */
abstract class FolkModel extends HierarchicalModel<Neighbour> {
    /** From the hips to the ground, in pixels, and what a leg stretches at most. */
    private static final float HIP = 12;
    private static final double REACH = 11.85;
    private static final float LEG_SIDE = 2;
    private static final float MAX_HEAD_TURN = 75;
    /** Minecraft's walking amount from which only the steps move the legs. */
    private static final float FULL_STEP = 0.25F;
    private static final float WAVE_UP = 7;

    private final ModelPart root;
    private final ModelPart hips;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    protected final ModelPart leftArm;
    protected final ModelPart leftForearm;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;
    private final ModelPart skirtFront;
    private final ModelPart skirtBack;
    /** In the right hand, to be eaten. */
    private final ModelPart food;
    private final List<ModelPart> joints;

    FolkModel(ModelPart root) {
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
        food = rightForearm.getChild("food");
        joints = root.getAllParts().toList();
    }

    /** Whether they greet with the right hand, and not the left. */
    protected abstract boolean wavesRight();

    /**
     * What each one carries, once the body is in its place.
     *
     * @param at   ticks into this gesture
     * @param lean of the back, in degrees: what hangs hangs down all the same
     */
    protected abstract void dress(Gesture gesture, float at, BodyPose pose, float lean, float sway);

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Neighbour who, float limbSwing, float amount, float age, float yaw, float pitch) {
        joints.forEach(ModelPart::resetPose);
        float partial = age - who.tickCount;
        Gesture gesture = who.gesture();
        float at = who.gestureAge(partial);
        Motion.Now m = who.body.motion.at(partial);
        double phase = limbSwing * 0.6662;
        Gait gait = Gait.of(phase, amount, false, age, m);
        float walking = Math.max(Mth.clamp(amount / FULL_STEP, 0, 1), m.air());

        BodyPose pose = who.body.settle(FolkPoses.of(who.who(), gesture, at), who.gestureNumber(), age);
        if (gesture == Gesture.STAND) {
            pose = BodyPose.lerp(pose, FolkPoses.WALK, walking);
        }
        float wave = who.waveAge(partial);
        float up = Mth.clamp(Math.min(wave, Neighbour.WAVE_TICKS - wave) / WAVE_UP, 0, 1);
        if (up > 0) {
            float side = Mth.sin(wave * 0.75F) * 16;
            BodyPose.Arm raised = wavesRight() ? FolkPoses.WAVES.right() : FolkPoses.WAVES.left();
            raised = new BodyPose.Arm(raised.x(), raised.y(), raised.z() + side, raised.elbow());
            BodyPose waves = wavesRight() ? new BodyPose(pose.trunk(), raised, pose.left(), pose.blade(), pose.feet())
                    : new BodyPose(pose.trunk(), pose.right(), raised, pose.blade(), pose.feet());
            pose = BodyPose.lerp(pose, waves, up);
        }

        float breath = Mth.sin(age * 0.09F);
        BodyPose.Feet feet = pose.feet();
        hips.y = HIP + Mth.lerp(walking, feet.drop(), gait.drop());
        double down = HIP - feet.drop();
        Leg right = Leg.lerp(Leg.standing(feet.right(), LEG_SIDE - feet.apart(), down, REACH), gait.right(), walking);
        Leg left = Leg.lerp(Leg.standing(feet.left(), feet.apart() - LEG_SIDE, down, REACH), gait.left(), walking);
        turn(rightLeg, right.thighX(), 0, right.thighZ());
        turn(rightShin, right.shin(), 0, 0);
        turn(leftLeg, left.thighX(), 0, left.thighZ());
        turn(leftShin, left.shin(), 0, 0);
        turn(skirtFront, Math.min(-2, Math.min(right.thighX(), left.thighX()) * 0.85F), 0, 0);
        turn(skirtBack, Math.max(Math.max(3, Math.max(right.thighX(), left.thighX()) * 0.8F), feet.drop() * 8 * (1 - walking)), 0, 0);

        BodyPose.Trunk trunk = pose.trunk();
        float lean = trunk.lean() + gait.lean() * walking + breath * 0.8F;
        float twist = trunk.twist() + gait.twist() * walking;
        turn(torso, lean, twist, trunk.side());
        turn(head, pitch + trunk.nod() - lean, Mth.clamp(yaw, -MAX_HEAD_TURN, MAX_HEAD_TURN) - twist, -trunk.side());
        float swing = Mth.cos((float) phase) * amount * gait.armSwing() * walking * Mth.RAD_TO_DEG * 0.9F;
        arm(rightArm, rightForearm, pose.right(), -swing, breath);
        arm(leftArm, leftForearm, pose.left(), swing, -breath);

        float into = gesture.ticks() == 0 ? at : at % gesture.ticks();
        food.visible = gesture == Gesture.EAT && into > 10 && into < 80;
        dress(gesture, into, pose, lean, Mth.sin(age * 0.11F) * 1.6F + Mth.cos((float) phase * 2) * 4 * walking);
    }

    private static void arm(ModelPart upper, ModelPart forearm, BodyPose.Arm arm, float swing, float out) {
        turn(upper, arm.x() + swing, arm.y(), arm.z() + out);
        turn(forearm, -arm.elbow(), 0, 0);
    }

    /** Degrees, on top of what the shape already turned it. */
    static void turn(ModelPart part, float x, float y, float z) {
        part.xRot += x * Mth.DEG_TO_RAD;
        part.yRot += y * Mth.DEG_TO_RAD;
        part.zRot += z * Mth.DEG_TO_RAD;
    }
}
