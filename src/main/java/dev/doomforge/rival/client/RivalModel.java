package dev.doomforge.rival.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.anim.core.Gait;
import dev.doomforge.anim.core.Leg;
import dev.doomforge.anim.core.Motion;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.client.PosesBlows;
import dev.doomforge.foe.client.StruckPause;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.Stance;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Moves the joints that every rival has: it walks as the player does, and stands, guards and strikes with the poses
 * of {@link RivalPoses}. Its clothes and its weapon belong to each one.
 */
public abstract class RivalModel<T extends Rival> extends HierarchicalModel<T> implements PosesBlows {
    /** From the hips to the ground, in pixels, and what a leg stretches at most. */
    private static final float HIP = 12;
    private static final double REACH = 11.85;
    /** Where the legs hang from, to each side. */
    private static final float LEG_SIDE = 2;
    private static final float MAX_HEAD_TURN = 80;
    /** Minecraft's walking amount from which only the steps move the legs. */
    private static final float FULL_STEP = 0.25F;

    /** The left leg thrown ahead, the right one left behind, and the hips down between them. */
    private static final BodyPose.Feet LONG_STEP = new BodyPose.Feet(-10, 10, 2.6F, 3.5F);

    /** A joint and all it hangs from, the outermost first. */
    private final Map<String, ModelPart[]> chains = new HashMap<>();
    private final ModelPart root;
    protected final ModelPart hips;
    protected final ModelPart torso;
    protected final ModelPart head;
    protected final ModelPart rightArm;
    protected final ModelPart rightForearm;
    protected final ModelPart leftArm;
    protected final ModelPart leftForearm;
    protected final ModelPart rightLeg;
    protected final ModelPart rightShin;
    protected final ModelPart leftLeg;
    protected final ModelPart leftShin;
    protected final ModelPart cape;
    protected final ModelPart capeLow;
    private final List<ModelPart> joints;
    /** How far gone it is, from 0 to 1, for whoever takes its time to die. Set before each one is drawn. */
    float dying;

    protected RivalModel(ModelPart root) {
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
        cape = torso.getChild("cape");
        capeLow = cape.getChild("cape_low");
        chains.put("right_hand", new ModelPart[] {hips, torso, rightArm, rightForearm});
        chains.put("left_hand", new ModelPart[] {hips, torso, leftArm, leftForearm});
        chains.put("chest", new ModelPart[] {hips, torso});
        joints = root.getAllParts().toList();
    }

    /** For {@link #locate}: the joints from the hips to this one. */
    protected final void chain(String name, ModelPart... joints) {
        chains.put(name, joints);
    }

    /** What shines white when it is about to parry; null for whoever does not. Its chain is {@link KnightModel#SWORD}. */
    @Nullable
    protected ModelPart blade() {
        return null;
    }

    /** Pixels from the hand to the point of it. */
    protected float bladeLength() {
        return 22;
    }

    /** How much of a long step forward its legs show, from 0 to 1. */
    protected float stride(T entity, @Nullable FoeMove move, float partial) {
        return 0;
    }

    /** How it stands in this stance, without blows. */
    protected abstract BodyPose standing(T entity, Stance stance);

    /** What hangs from the body, once the body is in its place. */
    protected abstract void dress(T entity, BodyPose pose, float moving, float age);

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        joints.forEach(ModelPart::resetPose);
        float onTime = age - entity.tickCount;
        float partial = StruckPause.partial(entity, onTime);
        int behind = Mth.ceil(Math.max(0, -partial));
        Stance stance = entity.stance();
        BodyPose pose = entity.body.towards(standing(entity, stance), entity.tickCount - behind, partial + behind);
        FoeMove move = FoeMove.of(entity);
        float busy = stance == Stance.STEP || stance == Stance.BROKEN ? 1 : 0;
        if (move != null && move.staggered()) {
            if (stance != Stance.BROKEN) {
                busy = move.slumped(entity, partial);
                pose = BodyPose.lerp(pose, RivalPoses.STAGGERED, busy);
            }
        } else if (move != null) {
            RivalPoses.Strike strike = RivalPoses.of(move.id());
            float raised = move.raised(entity, partial);
            float struck = move.struck(entity, partial);
            busy = Math.min(1, Math.max(raised, struck));
            pose = BodyPose.lerp(BodyPose.lerp(pose, strike.raised(), raised), strike.struck(), struck);
        }
        pose = entity.body.settle(pose, move, age - (onTime - partial));
        float stride = stride(entity, move, partial) * entity.body.motion.at(onTime).speed();
        if (stride > 0) {
            pose = pose.towards(LONG_STEP, stride);
        }
        apply(entity, pose, limbSwing, limbSwingAmount, age, busy, netHeadYaw, headPitch);
    }

    private void apply(T entity, BodyPose pose, float limbSwing, float amount, float age, float busy, float yaw, float pitch) {
        Motion.Now m = entity.body.motion.at(age - entity.tickCount);
        double phase = limbSwing * 0.6662;
        Gait gait = Gait.of(phase, amount, false, age, m);
        float walking = Math.max(Mth.clamp(amount / FULL_STEP, 0, 1) * (1 - busy), m.air());
        float breath = Mth.sin(age * 0.09F) * (1 - busy);

        BodyPose.Feet feet = pose.feet();
        hips.y = HIP + Mth.lerp(walking, feet.drop(), gait.drop());
        double down = HIP - feet.drop();
        leg(rightLeg, rightShin, Leg.lerp(Leg.standing(feet.right(), LEG_SIDE - feet.apart(), down, REACH), gait.right(), walking));
        leg(leftLeg, leftShin, Leg.lerp(Leg.standing(feet.left(), feet.apart() - LEG_SIDE, down, REACH), gait.left(), walking));

        BodyPose.Trunk trunk = pose.trunk();
        float lean = trunk.lean() + gait.lean() * walking + breath;
        float twist = trunk.twist() + gait.twist() * walking;
        turn(torso, lean, twist, trunk.side());
        turn(head, pitch + trunk.nod() - lean, Mth.clamp(yaw, -MAX_HEAD_TURN, MAX_HEAD_TURN) - twist, -trunk.side());

        // With a weapon out the arms hardly swing.
        float swing = Mth.cos((float) phase) * amount * gait.armSwing() * walking * Mth.RAD_TO_DEG * (entity.drawn() ? 0.22F : 0.9F);
        float out = gait.armsOut() * walking + 1.2F * breath;
        arm(rightArm, rightForearm, pose.right(), -swing, out);
        arm(leftArm, leftForearm, pose.left(), swing, -out);

        // It hangs down whatever the back does, but never goes through it, and flies behind whoever runs.
        float fly = 34 * m.speed() * Math.max(0.2F, m.forward()) + 40 * m.air() * Math.max(0, -m.rise());
        float sway = Mth.sin(age * 0.11F) * 1.6F + Mth.cos((float) phase * 2) * 3 * walking;
        turn(cape, Math.max(5, 6 - lean * 0.8F) + fly + sway, 0, 0);
        turn(capeLow, 4 + fly * 0.35F + Mth.sin(age * 0.11F - 1) * 2.4F, 0, 0);
        dress(entity, pose, walking, age);
    }

    private static void leg(ModelPart thigh, ModelPart shin, Leg leg) {
        turn(thigh, leg.thighX(), 0, leg.thighZ());
        turn(shin, leg.shin(), 0, 0);
    }

    private static void arm(ModelPart upper, ModelPart forearm, BodyPose.Arm arm, float swing, float out) {
        turn(upper, arm.x() + swing, arm.y(), arm.z() + out);
        turn(forearm, -arm.elbow(), 0, 0);
    }

    /** Degrees, on top of what the shape already turned it. */
    protected static void turn(ModelPart part, float x, float y, float z) {
        part.xRot += x * Mth.DEG_TO_RAD;
        part.yRot += y * Mth.DEG_TO_RAD;
        part.zRot += z * Mth.DEG_TO_RAD;
    }

    /** How far forward the leg that is further ahead is, in degrees and negative; for the cloth over it. */
    protected final float foremost() {
        return Math.min(rightLeg.xRot, leftLeg.xRot) * Mth.RAD_TO_DEG;
    }

    protected final float hindmost() {
        return Math.max(rightLeg.xRot, leftLeg.xRot) * Mth.RAD_TO_DEG;
    }

    /**
     * Where something of it is as it was last drawn, in blocks from the feet: to the right of the body, up and ahead.
     *
     * @param chain {@code right_hand}, {@code left_hand}, {@code chest} or one of its own
     */
    final Vector3f locate(T entity, String chain, float x, float y, float z) {
        PoseStack pose = new PoseStack();
        for (ModelPart part : chains.get(chain)) {
            part.translateAndRotate(pose);
        }
        Vector3f at = pose.last().pose().transformPosition(x / 16, y / 16, z / 16, new Vector3f());
        return new Vector3f(-at.x, 1.501F - at.y, -at.z).mul(entity.getScale());
    }

    /** To draw only this joint and what hangs from it, exactly where it is. */
    final void follow(String chain, PoseStack pose) {
        ModelPart[] parts = chains.get(chain);
        for (int i = 0; i < parts.length - 1; i++) {
            parts[i].translateAndRotate(pose);
        }
    }
}
