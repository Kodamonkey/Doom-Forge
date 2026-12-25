package dev.doomforge.bestiary.client;

import static dev.doomforge.bestiary.client.Pose.key;
import static dev.doomforge.bestiary.client.Pose.pose;
import static dev.doomforge.bestiary.client.Shapes.box;
import static dev.doomforge.bestiary.client.Shapes.part;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.bestiary.Stalker;
import dev.doomforge.foe.FoeMove;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** Tall, starved and hooded; it walks bent, with its claws near the ground. */
final class StalkerModel extends CreatureModel<Stalker> {
    /** Running at a back: folded forward, the claws trailing behind. */
    private static final Pose RUSH = pose(
            key("body", 34, 0, 0, 0, 1, -1),
            key("neck", -10, 0, 0),
            key("head", -20, 0, 0),
            key("right_arm", 74, 0, 16), key("right_fore", -6, 0, 0),
            key("left_arm", 74, 0, -16), key("left_fore", -6, 0, 0),
            key("mantle_back", 34, 0, 0));
    private static final Pose REARED = pose(
            key("hips", 0, 18, 0, 0, 0.5F, 1),
            key("body", -30, 14, 0),
            key("neck", 4, 0, 0),
            key("head", 14, -26, 0),
            key("right_arm", -150, 0, -34), key("right_fore", -14, 0, 0),
            key("left_arm", -14, -12, -24), key("left_fore", -50, 0, 0),
            key("right_claw_a", -10, 0, 16), key("right_claw_c", -10, 0, -16),
            key("left_claw_a", -10, 0, 16), key("left_claw_c", -10, 0, -16),
            key("mantle_back", 12, 0, 0), key("mantle_right", -26, 0, 24), key("mantle_left", -26, 0, -24),
            key("right_leg", 22, 0, 0), key("right_shin", -6, 0, 0),
            key("left_leg", -26, 0, 0), key("left_shin", 8, 0, 0));
    private static final Pose RAKED = pose(
            key("hips", 0, -26, 0, 0, 2.5F, -3),
            key("body", 34, -24, 0),
            key("neck", -6, 0, 0),
            key("head", -14, 34, 0),
            key("right_arm", -58, -30, 0), key("right_fore", 10, 0, 0),
            key("left_arm", 46, 0, -26), key("left_fore", -12, 0, 0),
            key("mantle_back", 26, 0, 0),
            key("right_leg", 26, 0, 0, 0, 2, 1), key("right_shin", 8, 0, 0),
            key("left_leg", -44, 0, 0, 0, 2, -2), key("left_shin", 24, 0, 0), key("left_foot", 18, 0, 0));
    /** Its veil torn: thrown back on its knees, propped on its claws, its chest open to whoever did it and clear of them. */
    private static final Pose TORN = pose(
            key("hips", -8, 0, 0, 0, 5.5F, 1),
            key("body", -40, 0, 7),
            key("neck", -12, 0, 0),
            key("head", 34, 0, 10),
            key("right_arm", 96, 0, 26), key("right_fore", 22, 0, 0),
            key("left_arm", 88, 0, -30), key("left_fore", 26, 0, 0),
            key("mantle_back", 26, 0, 0),
            key("right_leg", -34, 0, 8, 0, 5, 0), key("right_shin", 66, 0, 0), key("right_foot", -2, 0, 0),
            key("left_leg", -46, 0, -8, 0, 5, 0), key("left_shin", 74, 0, 0), key("left_foot", 2, 0, 0));
    /** Dying: on its knees, claws on the ground. */
    private static final Pose KNEELING = pose(
            key("hips", 0, 0, 0, 0, 5.5F, 2),
            key("body", 28, 0, 8),
            key("neck", 22, 0, 0),
            key("head", 34, 0, 10),
            key("right_arm", 40, 0, 16), key("right_fore", -74, 0, 0),
            key("left_arm", 46, 0, -12), key("left_fore", -88, 0, 0),
            key("right_leg", -34, 0, 6, 0, 5, 1), key("right_shin", 72, 0, 0), key("right_foot", -6, 0, 0),
            key("left_leg", -44, 0, -6, 0, 5, 1), key("left_shin", 78, 0, 0), key("left_foot", -6, 0, 0));
    private static final Pose FALLEN = pose(
            key("hips", 34, 0, 6, 0, 9, 0),
            key("body", 40, 0, 8),
            key("neck", -4, 0, 0),
            key("head", -14, 30, 20),
            key("right_arm", -176, 0, -20), key("right_fore", 34, 0, 0),
            key("left_arm", -164, 0, 34), key("left_fore", 30, 0, 0),
            key("mantle_back", -10, 0, 0),
            key("right_leg", 106, 0, 12, 0, 11, 0), key("right_shin", -50, 0, 0), key("right_foot", 70, 0, 0),
            key("left_leg", 100, 0, -14, 0, 11, 0), key("left_shin", -40, 0, 0), key("left_foot", 70, 0, 0),
            key("right_claw_b", 14, 0, 0),
            key("left_claw_b", 14, 0, 0));

    private final ModelPart hips = find("hips");
    private final ModelPart body = find("body");
    private final ModelPart neck = find("neck");
    private final ModelPart head = find("head");
    private final ModelPart cowlTip = find("cowl_tip");
    private final ModelPart mantleBack = find("mantle_back");
    private final ModelPart mantleRight = find("mantle_right");
    private final ModelPart mantleLeft = find("mantle_left");
    private final ModelPart loin = find("loin");
    private final ModelPart rightArm = find("right_arm");
    private final ModelPart leftArm = find("left_arm");
    private final ModelPart rightFore = find("right_fore");
    private final ModelPart leftFore = find("left_fore");
    private final ModelPart rightLeg = find("right_leg");
    private final ModelPart leftLeg = find("left_leg");
    private final ModelPart rightShin = find("right_shin");
    private final ModelPart leftShin = find("left_shin");
    private final Laid rush = lay(RUSH);
    private final Laid reared = lay(REARED);
    private final Laid raked = lay(RAKED);
    private final Laid torn = lay(TORN);
    private final Laid kneeling = lay(KNEELING);
    private final Laid fallen = lay(FALLEN);
    /** How much of the body shows, from 0 to 1. */
    float seen = 1;

    StalkerModel(ModelPart root) {
        super(root, RenderType::entityTranslucent);
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = part(root, "hips", 0, 8, 1, 0, 0, 0,
                box(54, 27, -3, -2, -2, 6, 4, 4));   // hide
        PartDefinition body = part(hips, "body", 0, -1, 0, 30, 0, 0,
                box(0, 18, -2.5F, -8, -1.5F, 5, 8, 3),   // ribs
                box(56, 14, -5, -14, -3, 10, 7, 6));   // hide
        PartDefinition neck = part(body, "neck", 0, -13, -1, 22, 0, 0,
                box(90, 26, -1.5F, -4, -1.5F, 3, 5, 3));   // hide
        PartDefinition head = part(neck, "head", 0, -3.5F, 0, -46, 0, 0,
                box(24, 15, -2.5F, -4, -4, 5, 5, 6),   // face
                box(36, 34, -1.5F, -1, -7, 3, 2, 4));   // snout
        part(head, "cowl", 0, -3, 0, 12, 0, 0,
                box(56, 0, -3.5F, -2.5F, -3.5F, 7, 5, 9));   // cloth
        part(head, "cowl_tip", 0, -4, 5, -34, 0, 0,
                box(102, 25, -2, -1, 0, 4, 3, 7));   // cloth
        part(body, "right_thorn", -4, -13, 1, -34, 0, -24,
                box(102, 14, -1, -8, -1, 2, 9, 2));   // bone
        part(body, "left_thorn", 4, -13, 1, -28, 0, 30,
                box(16, 18, -1, -6, -1, 2, 7, 2));   // bone
        part(body, "mantle_back", 0, -13, 3, -14, 0, 0,
                box(0, 0, -6, 0, 0, 12, 18, 0));   // rags
        part(body, "mantle_right", -5, -13, 0, -18, 62, 6,
                box(24, 0, -4, 0, 0, 8, 15, 0));   // rags
        part(body, "mantle_left", 5, -13, 0, -18, -62, -6,
                box(40, 0, -4, 0, 0, 8, 15, 0));   // rags
        part(hips, "loin", 0, 1, -2, -4, 0, 0,
                box(46, 15, -2.5F, 0, 0, 5, 9, 0));   // rags
        PartDefinition rightArm = part(body, "right_arm", -5.5F, -12, -1, -34, 0, 9,
                box(88, 0, -1.5F, -1, -1.5F, 3, 11, 3));   // hide
        PartDefinition rightFore = part(rightArm, "right_fore", -0.5F, 9.5F, 0, -30, 0, -6,
                box(112, 0, -1, 0, -1, 2, 11, 2));   // bone
        part(rightFore, "right_claw_a", -1, 10.5F, 0, -8, 0, 12,
                box(36, 26, -0.5F, 0, -0.5F, 1, 7, 1));   // blade
        part(rightFore, "right_claw_b", 0, 10.5F, -1, -18, 0, 0,
                box(124, 25, -0.5F, 0, -0.5F, 1, 8, 1));   // blade
        part(rightFore, "right_claw_c", 1, 10.5F, 0, -8, 0, -12,
                box(40, 26, -0.5F, 0, -0.5F, 1, 7, 1));   // blade
        PartDefinition leftArm = part(body, "left_arm", 5.5F, -12, -1, -34, 0, -9,
                box(100, 0, -1.5F, -1, -1.5F, 3, 11, 3));   // hide
        PartDefinition leftFore = part(leftArm, "left_fore", 0.5F, 9.5F, 0, -30, 0, 6,
                box(120, 0, -1, 0, -1, 2, 11, 2));   // bone
        part(leftFore, "left_claw_a", -1, 10.5F, 0, -8, 0, 12,
                box(16, 27, -0.5F, 0, -0.5F, 1, 7, 1));   // blade
        part(leftFore, "left_claw_b", 0, 10.5F, -1, -18, 0, 0,
                box(32, 26, -0.5F, 0, -0.5F, 1, 8, 1));   // blade
        part(leftFore, "left_claw_c", 1, 10.5F, 0, -8, 0, -12,
                box(20, 27, -0.5F, 0, -0.5F, 1, 7, 1));   // blade
        PartDefinition rightLeg = part(root, "right_leg", -2.5F, 9, 1, -30, 0, 3,
                box(112, 13, -1.5F, -1, -2, 3, 8, 4));   // hide
        PartDefinition rightShin = part(rightLeg, "right_shin", 0, 6.5F, 0, 62, 0, 0,
                box(46, 24, -1, 0, -1, 2, 7, 2));   // hide
        part(rightShin, "right_foot", 0, 6, 0, -32, 0, -3,
                box(74, 27, -1.5F, 0, -4, 3, 3, 5));   // bone
        PartDefinition leftLeg = part(root, "left_leg", 2.5F, 9, 1, -30, 0, -3,
                box(88, 14, -1.5F, -1, -2, 3, 8, 4));   // hide
        PartDefinition leftShin = part(leftLeg, "left_shin", 0, 6.5F, 0, 62, 0, 0,
                box(24, 26, -1, 0, -1, 2, 7, 2));   // hide
        part(leftShin, "left_foot", 0, 6, 0, -32, 0, 3,
                box(0, 29, -1.5F, 0, -4, 3, 3, 5));   // bone
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
        super.renderToBuffer(pose, out, light, overlay, FastColor.ARGB32.color((int) (FastColor.ARGB32.alpha(colour) * seen), colour));
    }

    @Override
    protected void live(Stalker entity, float swing, float amount, float age, float headYaw, float headPitch) {
        rush.lay(Mth.clamp((amount - 0.62f) * 3, 0, 1));
        float beat = swing * 0.5f;
        float breath = Mth.sin(age * 0.09f);
        body.xRot += breath * 0.03f;
        neck.xRot -= breath * 0.04f;
        head.yRot += headYaw * 0.8f;
        head.xRot += headPitch * 0.8f;
        head.zRot += Mth.sin(age * 0.05f) * 0.09f * (1 - amount); // It tilts its head, listening.
        rightArm.zRot += (0.03f + 0.03f * breath);
        leftArm.zRot -= (0.03f + 0.03f * breath);
        rightFore.xRot += Mth.sin(age * 0.13f) * 0.06f;
        leftFore.xRot += Mth.sin(age * 0.11f + 1) * 0.06f;
        stride(rightLeg, rightShin, beat, amount);
        stride(leftLeg, leftShin, beat + Mth.PI, amount);
        hips.y += Mth.cos(beat * 2) * 0.7f * amount;
        hips.yRot += Mth.cos(beat) * 0.14f * amount;
        body.yRot -= Mth.cos(beat) * 0.2f * amount;
        rightArm.xRot -= Mth.cos(beat) * 0.35f * amount;
        leftArm.xRot += Mth.cos(beat) * 0.35f * amount;
        float wind = Mth.sin(age * 0.12f) * 0.06f + amount * 0.45f;
        mantleBack.xRot += wind;
        mantleRight.xRot += wind * 0.6f + Mth.sin(age * 0.1f + 1.3f) * 0.05f;
        mantleLeft.xRot += wind * 0.6f + Mth.sin(age * 0.1f + 2.6f) * 0.05f;
        cowlTip.xRot += wind;
        loin.xRot -= Math.abs(Mth.cos(beat)) * 0.35f * amount;
    }

    private static void stride(ModelPart thigh, ModelPart shin, float beat, float amount) {
        thigh.xRot += Mth.cos(beat) * 0.75f * amount;
        shin.xRot += Math.max(0, Mth.sin(beat)) * 0.7f * amount;
    }

    @Override
    protected void strike(Stalker entity, FoeMove move, float raised, float struck, float partial) {
        reared.lay(raised);
        raked.lay(struck);
    }

    @Override
    protected void stagger(Stalker entity, float slumped, float age) {
        torn.lay(slumped);
        head.zRot += Mth.sin(age * 0.3f) * 0.18f * slumped;
        body.zRot += Mth.sin(age * 0.15f) * 0.05f * slumped;
    }

    @Override
    protected void die(Stalker entity, float ticks) {
        kneeling.lay(ease(ticks, 0, 5));
        fallen.lay(ease(ticks, 4, 12));
    }

    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return new Vector3f(0.45f, 2.3f, 0.4f);
    }
}
