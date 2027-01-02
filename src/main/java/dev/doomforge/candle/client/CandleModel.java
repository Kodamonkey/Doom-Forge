package dev.doomforge.candle.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.anim.core.Gait;
import dev.doomforge.anim.core.Leg;
import dev.doomforge.anim.core.Motion;
import dev.doomforge.candle.CandleSergeant;
import dev.doomforge.candle.CandleSoldier;
import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.client.PosesBlows;
import dev.doomforge.foe.client.SenseCues;
import dev.doomforge.foe.client.StruckPause;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.rival.core.BodyPose;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * Moves the three soldiers: they walk as the player does and strike with {@link CandlePoses}. The flame on their head is as big
 * as what they know of whoever looks at it, and the three of a sergeant go out as it is worn down.
 */
final class CandleModel extends HierarchicalModel<CandleSoldier> implements PosesBlows {
    /** From the hips to the ground, in pixels, and what a leg stretches at most. */
    private static final float HIP = 12;
    private static final double REACH = 11.85;
    private static final float MAX_HEAD_TURN = 75;
    /** Minecraft's walking amount from which only the steps move the legs. */
    private static final float FULL_STEP = 0.25F;
    private static final float STRING = 28;
    /** Of a flame that knows nothing. */
    private static final float LOW = 0.45F;
    /** Blocks that the candle, or the crown of them, burns above its head. */
    private static final float WAX = 0.6F;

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
    /** Null for the bodies that do not have it. */
    @Nullable
    private final ModelPart stub;
    @Nullable
    private final ModelPart bow;
    @Nullable
    private final ModelPart cape;
    @Nullable
    private final ModelPart handBell;
    @Nullable
    private final ModelPart beltBell;
    /** The last to go out, first. */
    private final List<ModelPart> flames;
    private final List<ModelPart> joints;

    CandleModel(ModelPart root) {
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
        stub = child(leftForearm, "stub");
        bow = child(leftForearm, "bow");
        cape = child(torso, "cape");
        handBell = child(leftForearm, "hand_bell");
        beltBell = child(hips, "belt_bell");
        ModelPart crown = child(head, "crown");
        flames = crown == null ? List.of(head.getChild("candle").getChild("flame"))
                : List.of(crown.getChild("candle").getChild("flame"), crown.getChild("candle_right").getChild("flame_right"),
                        crown.getChild("candle_left").getChild("flame_left"));
        joints = root.getAllParts().toList();
    }

    @Nullable
    private static ModelPart child(ModelPart of, String name) {
        return of.hasChild(name) ? of.getChild(name) : null;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /**
     * Beside its head, on the side of the weapon; a bow says it before its eyes, as all of them, and a sergeant, whose crown is
     * as wide as that, over it.
     */
    @Nullable
    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return switch (((CandleSoldier) entity).soldier()) {
            case CANDLE -> new Vector3f(0.75F, entity.getBbHeight() - 0.2F, 0);
            case ARCHER -> null;
            case SERGEANT -> new Vector3f(0, entity.getBbHeight() + WAX + 0.1F, 0);
        };
    }

    /** Its head, wherever it has fallen to. */
    @Override
    public Vector3f starSpot(LivingEntity entity) {
        PoseStack pose = new PoseStack();
        for (ModelPart part : List.of(root, hips, torso, head)) {
            part.translateAndRotate(pose);
        }
        Vector3f at = pose.last().pose().transformPosition(0, -7 / 16F, 0, new Vector3f());
        return new Vector3f(-at.x, 1.501F - at.y, -at.z);
    }

    @Override
    public float top(LivingEntity entity) {
        return entity.getBbHeight() + WAX;
    }

    @Override
    public void setupAnim(CandleSoldier entity, float limbSwing, float amount, float age, float yaw, float pitch) {
        joints.forEach(ModelPart::resetPose);
        float onTime = age - entity.tickCount;
        float partial = StruckPause.partial(entity, onTime);
        int behind = Mth.ceil(Math.max(0, -partial));
        BodyPose pose = entity.body.towards(standing(entity), entity.tickCount - behind, partial + behind);
        FoeMove move = FoeMove.of(entity);
        float busy = 0;
        float raised = 0;
        if (move != null && move.staggered()) {
            busy = move.slumped(entity, partial);
            pose = BodyPose.lerp(pose, entity instanceof CandleSergeant && move.open() ? CandlePoses.SERGEANT_BROKEN : CandlePoses.STAGGERED, busy);
        } else if (move != null) {
            CandlePoses.Strike strike = CandlePoses.of(move.id());
            float struck = move.struck(entity, partial);
            raised = move.raised(entity, partial);
            busy = Math.min(1, Math.max(raised, struck));
            pose = BodyPose.lerp(BodyPose.lerp(pose, strike.raised(), raised), strike.struck(), struck);
            raised *= 1 - struck;
        }
        pose = entity.body.settle(pose, move, age - (onTime - partial));
        apply(entity, pose, limbSwing, amount, age, busy, yaw, pitch);
        hold(entity, pose, move, raised);
        burn(entity, age);
    }

    private static BodyPose standing(CandleSoldier entity) {
        boolean fights = entity.isAggressive();
        return switch (entity.soldier()) {
            case CANDLE -> fights ? CandlePoses.CANDLE_READY : CandlePoses.CANDLE_IDLE;
            case ARCHER -> fights ? CandlePoses.ARCHER_READY : CandlePoses.ARCHER_IDLE;
            case SERGEANT -> fights ? CandlePoses.SERGEANT_READY : CandlePoses.SERGEANT_IDLE;
        };
    }

    private void apply(CandleSoldier entity, BodyPose pose, float limbSwing, float amount, float age, float busy, float yaw, float pitch) {
        Motion.Now m = entity.body.motion.at(age - entity.tickCount);
        double phase = limbSwing * 0.6662;
        Gait gait = Gait.of(phase, amount, false, age, m);
        float walking = Math.max(Mth.clamp(amount / FULL_STEP, 0, 1) * (1 - busy), m.air());
        float breath = Mth.sin(age * 0.09F) * (1 - busy);

        BodyPose.Feet feet = pose.feet();
        hips.y = HIP + Mth.lerp(walking, feet.drop(), gait.drop());
        double down = HIP - feet.drop();
        float side = leftLeg.x;
        leg(rightLeg, rightShin, Leg.lerp(Leg.standing(feet.right(), side - feet.apart(), down, REACH), gait.right(), walking));
        leg(leftLeg, leftShin, Leg.lerp(Leg.standing(feet.left(), feet.apart() - side, down, REACH), gait.left(), walking));
        turn(skirtFront, Math.min(-2, Math.min(rightLeg.xRot, leftLeg.xRot) * Mth.RAD_TO_DEG * 0.85F), 0, 0);
        turn(skirtBack, Math.max(3, Math.max(rightLeg.xRot, leftLeg.xRot) * Mth.RAD_TO_DEG * 0.8F), 0, 0);

        BodyPose.Trunk trunk = pose.trunk();
        float lean = trunk.lean() + gait.lean() * walking + breath;
        float twist = trunk.twist() + gait.twist() * walking;
        turn(torso, lean, twist, trunk.side());
        turn(head, pitch + trunk.nod() - lean, Mth.clamp(yaw, -MAX_HEAD_TURN, MAX_HEAD_TURN) - twist, -trunk.side());
        float swing = Mth.cos((float) phase) * amount * gait.armSwing() * walking * Mth.RAD_TO_DEG * (entity.isAggressive() ? 0.22F : 0.9F);
        arm(rightArm, rightForearm, pose.right(), -swing, breath);
        arm(leftArm, leftForearm, pose.left(), swing, -breath);
        if (cape != null) {
            float fly = 34 * m.speed() * Math.max(0.2F, m.forward()) + 40 * m.air() * Math.max(0, -m.rise());
            float sway = Mth.sin(age * 0.11F) * 1.6F + Mth.cos((float) phase * 2) * 3 * walking;
            turn(cape, Math.max(5, 6 - lean * 0.8F) + fly + sway, 0, 0);
            turn(cape.getChild("cape_low"), 4 + fly * 0.35F + Mth.sin(age * 0.11F - 1) * 2.4F, 0, 0);
        }
    }

    private void hold(CandleSoldier entity, BodyPose pose, @Nullable FoeMove move, float raised) {
        String blow = move == null ? "" : move.id();
        turn(weapon, pose.blade().x(), pose.blade().y(), pose.blade().z());
        if (stub != null) {
            stub.visible = blow.equals(CandleBlows.STUB) && raised > 0.01F && move.elapsed(entity, 0) < move.windup();
        }
        if (bow != null) {
            boolean shoots = blow.equals(FoeMove.BOW);
            weapon.visible = blow.equals(CandleBlows.KNIFE.opener().id());
            bow.getChild("arrow").visible = shoots && raised > 0.01F && move.elapsed(entity, 0) < move.windup();
            float drawn = shoots ? STRING * raised : 0;
            turn(bow.getChild("string_up"), drawn, 0, 0);
            turn(bow.getChild("string_low"), drawn, 0, 0);
        }
        if (handBell != null && beltBell != null) {
            handBell.visible = blow.equals(CandleBlows.RING);
            beltBell.visible = !handBell.visible;
        }
    }

    private void burn(CandleSoldier entity, float age) {
        float knows = Math.max(entity.isAggressive() ? 1 : 0, Math.min(1, (float) SenseCues.step(entity) / Awareness.STEP_STARTLED));
        float size = Mth.lerp(knows, LOW, 1.15F);
        float left = entity instanceof CandleSergeant sergeant ? sergeant.posture() : 1;
        FoeMove move = FoeMove.of(entity);
        boolean out = entity.deathTime > 0 || entity instanceof CandleSergeant && move != null && move.open();
        for (int i = 0; i < flames.size(); i++) {
            ModelPart flame = flames.get(i);
            flame.visible = !out && left * flames.size() > i;
            float flicker = 1 + 0.1F * Mth.sin(age * 0.9F + i * 2) + 0.06F * Mth.sin(age * 2.3F + i);
            flame.xScale = flame.zScale = 0.6F + 0.4F * size;
            flame.yScale = size * flicker;
        }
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
    private static void turn(ModelPart part, float x, float y, float z) {
        part.xRot += x * Mth.DEG_TO_RAD;
        part.yRot += y * Mth.DEG_TO_RAD;
        part.zRot += z * Mth.DEG_TO_RAD;
    }
}
