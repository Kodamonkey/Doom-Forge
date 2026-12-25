package dev.doomforge.bestiary.client;

import static dev.doomforge.bestiary.client.Pose.key;
import static dev.doomforge.bestiary.client.Pose.pose;
import static dev.doomforge.bestiary.client.Shapes.box;
import static dev.doomforge.bestiary.client.Shapes.part;

import dev.doomforge.bestiary.Cinderling;
import dev.doomforge.foe.FoeMove;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** A hound burnt to ash that hunts on its knuckles, with fire left only in its belly and its mouth. */
final class CinderlingModel extends CreatureModel<Cinderling> {
    private static final Pose CROUCH = pose(
            key("body", 22, 0, 0, 0, 2.5F, 3),
            key("hips", -20, 0, 0),
            key("head", -34, 0, 0),
            key("jaw", 26, 0, 0),
            key("tail", -46, 0, 0),
            key("right_arm", -76, 0, 20), key("right_hand", 34, 0, 0),
            key("left_arm", -76, 0, -20), key("left_hand", 34, 0, 0),
            key("right_leg", -26, 0, 0, 0, 1, 2), key("right_foot", 30, 0, 0),
            key("left_leg", -26, 0, 0, 0, 1, 2), key("left_foot", 30, 0, 0),
            key("spine_a", 26, 0, 0), key("spine_b", 26, 0, -8), key("spine_c", 28, 0, 8), key("spine_d", 24, 0, 0));
    private static final Pose POUNCE = pose(
            key("body", -8, 0, 0, 0, -1, -1),
            key("hips", 6, 0, 0),
            key("head", -14, 0, 0),
            key("jaw", 40, 0, 0),
            key("tail", -10, 0, 0),
            key("right_arm", -108, 0, 12), key("right_hand", 20, 0, 0),
            key("left_arm", -108, 0, -12), key("left_hand", 20, 0, 0),
            key("right_leg", 74, 0, 0), key("right_foot", -34, 0, 0),
            key("left_leg", 66, 0, 0), key("left_foot", -30, 0, 0));
    private static final Pose SLUMP = pose(
            key("body", 20, 0, 6, 0, 3.5F, 0),
            key("head", 26, 14, 10),
            key("jaw", 14, 0, 0),
            key("tail", -36, 0, 0),
            key("right_arm", -44, 0, 58), key("right_hand", 10, 0, 20),
            key("left_arm", -36, 0, -56), key("left_hand", 10, 0, -20),
            key("right_leg", -34, 0, 10, 0, 2, 0), key("right_foot", 40, 0, 0),
            key("left_leg", -34, 0, -10, 0, 2, 0), key("left_foot", 40, 0, 0));
    /** Dead: rolled up around its fire, about to burst. */
    private static final Pose CURLED = pose(
            key("body", 34, 0, 0, 0, 4, 0),
            key("hips", -64, 0, 0),
            key("head", 36, 0, 0, 0, -1, 2),
            key("jaw", -10, 0, 0),
            key("tail", -46, 0, 0),
            key("right_arm", -86, -30, -8, 0, 0, 1), key("right_hand", -46, 0, 0),
            key("left_arm", -86, 30, 8, 0, 0, 1), key("left_hand", -46, 0, 0),
            key("right_leg", -52, 0, 14, 0, 1, -2), key("right_foot", 60, 0, 0),
            key("left_leg", -52, 0, -14, 0, 1, -2), key("left_foot", 60, 0, 0),
            key("spine_a", 34, 0, 0), key("spine_b", 30, 0, -20), key("spine_c", 30, 0, 20), key("spine_d", 40, 0, 0));

    private final ModelPart body = find("body");
    private final ModelPart hips = find("hips");
    private final ModelPart head = find("head");
    private final ModelPart jaw = find("jaw");
    private final ModelPart tail = find("tail");
    private final ModelPart tailTip = find("tail_tip");
    private final ModelPart rightArm = find("right_arm");
    private final ModelPart leftArm = find("left_arm");
    private final ModelPart rightHand = find("right_hand");
    private final ModelPart leftHand = find("left_hand");
    private final ModelPart rightLeg = find("right_leg");
    private final ModelPart leftLeg = find("left_leg");
    private final ModelPart rightFoot = find("right_foot");
    private final ModelPart leftFoot = find("left_foot");
    private final Laid crouch = lay(CROUCH);
    private final Laid pounce = lay(POUNCE);
    private final Laid slump = lay(SLUMP);
    private final Laid curled = lay(CURLED);

    CinderlingModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = part(root, "body", 0, 14.5F, 0, -14, 0, 0,
                box(0, 0, -4, -4.5F, -7, 8, 7, 8),   // ash
                box(12, 30, -3, 1.5F, -6, 6, 2, 6));   // ribs
        PartDefinition hips = part(body, "hips", 0, -1, 1, 24, 0, 0,
                box(32, 0, -2.5F, -2.5F, 0, 5, 5, 6));   // ash
        PartDefinition head = part(body, "head", 0, -2, -6.5F, 20, 0, 0,
                box(32, 11, -3, -3, -5, 6, 4, 6),   // skull
                box(0, 51, -2, -1, -8, 4, 2, 3),   // snout
                box(46, 44, -1.5F, 0.6F, -6.5F, 3, 1, 5));   // maw
        part(head, "jaw", 0, 1, -0.5F, 16, 0, 0,
                box(24, 21, -2.5F, 0, -6.5F, 5, 2, 7));   // jaw
        part(head, "right_horn", -2.5F, -2, -1, 32, -20, 0,
                box(36, 30, -1, -1, 0, 2, 2, 6));   // shard
        part(head, "left_horn", 2.5F, -2, -1, 42, 26, 0,
                box(32, 45, -1, -1, 0, 2, 2, 4));   // shard
        part(body, "spine_a", 0.5F, -4, -5, -28, 0, 8,
                box(54, 0, -1.5F, -6, -1, 3, 7, 2));   // shard
        part(body, "spine_b", -2.5F, -4, -3, -36, 0, -22,
                box(56, 9, -1, -5, -1, 2, 6, 2));   // shard
        part(body, "spine_c", 2.5F, -4, -2, -44, 0, 26,
                box(52, 30, -1, -4, -1, 2, 5, 2));   // shard
        part(hips, "spine_d", 0, -2, 1.5F, -50, 0, -6,
                box(52, 37, -1, -4.5F, -1, 2, 5, 2));   // shard
        PartDefinition tail = part(hips, "tail", 0, -1, 5.5F, 20, 0, 0,
                box(0, 38, -1, -1, 0, 2, 2, 5));   // ash
        part(tail, "tail_tip", 0, 0, 4.5F, 24, 0, 0,
                box(44, 50, -0.5F, -0.5F, 0, 1, 1, 5));   // ember
        PartDefinition rightArm = part(body, "right_arm", -4, -1.5F, -4.5F, 22, 0, 12,
                box(0, 15, -2, -1.5F, -1.5F, 3, 7, 3));   // ash
        PartDefinition rightHand = part(rightArm, "right_hand", -0.5F, 5, 0, -26, 0, -10,
                box(14, 38, -1, 0, -1, 2, 5, 2),   // soot
                box(0, 45, -2, 4, -3, 4, 2, 4));   // claw
        PartDefinition leftArm = part(body, "left_arm", 4, -1.5F, -4.5F, 22, 0, -12,
                box(12, 15, -1, -1.5F, -1.5F, 3, 7, 3));   // ash
        part(leftArm, "left_hand", 0.5F, 5, 0, -26, 0, 10,
                box(22, 38, -1, 0, -1, 2, 5, 2),   // soot
                box(16, 45, -2, 4, -3, 4, 2, 4));   // claw
        PartDefinition rightLeg = part(root, "right_leg", -2.5F, 15, 5, -32, 0, 0,
                box(48, 21, -1.5F, -1, -1.5F, 3, 6, 3));   // ash
        part(rightLeg, "right_foot", 0, 4.5F, 0, 60, 0, 0,
                box(30, 38, -1, 0, -1, 2, 5, 2));   // claw
        PartDefinition leftLeg = part(root, "left_leg", 2.5F, 15, 5, -32, 0, 0,
                box(0, 25, -1.5F, -1, -1.5F, 3, 6, 3));   // ash
        part(leftLeg, "left_foot", 0, 4.5F, 0, 60, 0, 0,
                box(38, 38, -1, 0, -1, 2, 5, 2));   // claw
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    protected void live(Cinderling entity, float swing, float amount, float age, float headYaw, float headPitch) {
        float breath = Mth.sin(age * 0.22f);
        float still = 1 - amount;
        body.y += breath * 0.25f * still;
        jaw.xRot += (0.10f + 0.10f * breath) * still + 0.25f * amount;
        tail.yRot += Mth.sin(age * 0.17f) * 0.3f;
        tailTip.yRot += Mth.sin(age * 0.17f - 0.9f) * 0.45f;
        head.yRot += headYaw * 0.8f;
        head.xRot += headPitch * 0.8f;
        // It bounds: both hands, then both feet, one side a little ahead of the other.
        float beat = swing * 0.62f;
        body.xRot += Mth.sin(beat) * 0.22f * amount;
        body.y -= Math.max(0, Mth.sin(beat + 0.8f)) * 2.2f * amount;
        hips.xRot -= Mth.sin(beat + 0.5f) * 0.3f * amount;
        head.xRot -= Mth.sin(beat) * 0.16f * amount;
        limb(rightArm, rightHand, beat, 1.0f, 0.7f, amount);
        limb(leftArm, leftHand, beat + 0.45f, 1.0f, 0.7f, amount);
        limb(rightLeg, rightFoot, beat + 2.5f, 0.95f, 0.8f, amount);
        limb(leftLeg, leftFoot, beat + 2.95f, 0.95f, 0.8f, amount);
        float lift = Math.max(0, Mth.sin(beat + 0.8f)) * 2.2f * amount;
        rightLeg.y -= lift * 0.6f;
        leftLeg.y -= lift * 0.6f;
    }

    /** Swings from its root and folds while it comes forward. */
    private static void limb(ModelPart upper, ModelPart lower, float beat, float swing, float fold, float amount) {
        upper.xRot += Mth.cos(beat) * swing * amount;
        lower.xRot += Math.max(0, Mth.sin(beat)) * fold * amount;
    }

    @Override
    protected void strike(Cinderling entity, FoeMove move, float raised, float struck, float partial) {
        crouch.lay(raised);
        body.zRot += Mth.sin((entity.tickCount + partial) * 2.4f) * 0.035f * raised; // Wound up like a spring.
        if (entity.onGround() && struck > 0) {
            crouch.lay(struck * 0.75f); // Down again: it gathers itself up.
        } else {
            pounce.lay(struck);
        }
    }

    @Override
    protected void stagger(Cinderling entity, float slumped, float age) {
        slump.lay(slumped);
        head.zRot += Mth.sin(age * 0.4f) * 0.2f * slumped;
    }

    @Override
    protected void die(Cinderling entity, float ticks) {
        curled.lay(ease(ticks, 0, 5));
        float strain = ease(ticks, 5, 14);
        float swell = 1 + strain * 0.16f + Mth.sin(ticks * 2.6f) * 0.04f * strain;
        body.xScale = swell;
        body.yScale = swell;
        body.zScale = swell;
    }

    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return new Vector3f(0, 1.15f, 0.45f);
    }
}
