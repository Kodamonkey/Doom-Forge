package dev.doomforge.bestiary.client;

import static dev.doomforge.bestiary.client.Pose.key;
import static dev.doomforge.bestiary.client.Pose.pose;
import static dev.doomforge.bestiary.client.Shapes.box;
import static dev.doomforge.bestiary.client.Shapes.part;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.bestiary.LanternWraith;
import dev.doomforge.bestiary.core.Volley;
import dev.doomforge.foe.FoeMove;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** A robe with nobody in it, an iron hat and a lantern on a crook. */
final class LanternWraithModel extends CreatureModel<LanternWraith> {
    /** The lantern up, feeding on it. */
    private static final Pose RAISED = pose(
            key("body", -16, 0, 0, 0, -2, 0),
            key("head", 6, 0, 0),
            key("right_arm", -80, 0, -14), key("right_hand", -10, 0, 0), key("staff", 66, 0, 0), key("lantern", 10, 0, 0),
            key("left_arm", -34, 0, -44), key("left_hand", -40, 0, 0), key("left_fingers", 34, 0, 0),
            key("skirt", 8, 0, 0), key("trail", -14, 0, 0), key("veil", 14, 0, 0));
    /** Loosing: the staff tilted at whoever it aims at. */
    private static final Pose LOOSED = pose(
            key("body", 14, 0, 0),
            key("head", -10, 0, 0),
            key("right_arm", -28, 0, -6), key("right_hand", 0, 0, 0), key("staff", 52, 0, 0), key("lantern", -30, 0, 0),
            key("left_arm", -62, 0, 0), key("left_hand", 30, 0, 0), key("left_fingers", 10, 0, 0),
            key("trail", 26, 0, 0), key("wisp", 20, 0, 0), key("veil", 24, 0, 0));
    /** Its light almost gone, hanging on the staff. */
    private static final Pose TIRED = pose(
            key("body", 22, 0, 4),
            key("head", 15, 0, 8),
            key("right_arm", -6, 0, 0), key("right_hand", -8, 0, 0), key("staff", 0, 0, -6), key("lantern", -20, 0, 6),
            key("left_arm", 34, 0, -4), key("left_hand", 20, 0, 0),
            key("trail", -26, 0, 0), key("wisp", -18, 0, 0));
    private static final Pose SLUMP = pose(
            key("body", 34, 0, 12),
            key("head", 24, 0, 14),
            key("right_arm", 30, 0, 16), key("right_hand", 0, 0, 0), key("staff", 18, 0, 0), key("lantern", -44, 0, 0),
            key("left_arm", 28, 0, -20), key("left_hand", 24, 0, 0),
            key("trail", -40, 0, 0), key("wisp", -26, 0, 0));

    private final ModelPart body = find("body");
    private final ModelPart head = find("head");
    private final ModelPart brim = find("brim");
    private final ModelPart veil = find("veil");
    private final ModelPart skirt = find("skirt");
    private final ModelPart skirtFront = find("skirt_front");
    private final ModelPart skirtBack = find("skirt_back");
    private final ModelPart trail = find("trail");
    private final ModelPart wisp = find("wisp");
    private final ModelPart wispEnd = find("wisp_end");
    private final ModelPart lantern = find("lantern");
    private final ModelPart leftArm = find("left_arm");
    private final ModelPart rightArm = find("right_arm");
    private final ModelPart leftHand = find("left_hand");
    private final ModelPart[] toLantern = {root(), body, rightArm, find("right_hand"), find("staff"), lantern};
    private final Laid raised = lay(RAISED);
    private final Laid loosed = lay(LOOSED);
    private final Laid tired = lay(TIRED);
    private final Laid slump = lay(SLUMP);

    LanternWraithModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = part(root, "body", 0, 4, 0, 8, 0, 0,
                box(78, 0, -4, -7, -2.5F, 8, 8, 5),   // cloth
                box(58, 25, -5, -8, -3, 10, 3, 6));   // cloth
        PartDefinition head = part(body, "head", 0, -7.5F, -0.5F, 6, 0, 0,
                box(26, 15, -2.5F, -6, -2.5F, 5, 6, 5));   // mask
        part(head, "brim", 0, -4.5F, 0, -4, 0, 5,
                box(4, 0, -7, -1, -7, 14, 1, 14),   // hat
                box(60, 14, -4.5F, -3, -4.5F, 9, 2, 9),   // hat
                box(52, 34, -2.5F, -6, -2.5F, 5, 3, 5),   // hat
                box(96, 13, -1, -9, -1, 2, 3, 2));   // hat
        part(head, "veil", 0, -4, 3, 10, 0, 0,
                box(104, 12, -4, 0, 0, 8, 12, 0));   // rags
        PartDefinition skirt = part(body, "skirt", 0, 0.5F, 0, 6, 0, 0,
                box(4, 15, -3.5F, 0, -2, 7, 7, 4));   // cloth
        part(skirt, "skirt_front", 0, 0, -2.6F, -6, 0, 0,
                box(104, 0, -4.5F, 0, 0, 9, 12, 0));   // rags
        part(skirt, "skirt_back", 0, 0, 2.6F, 8, 0, 0,
                box(60, 0, -4.5F, 0, 0, 9, 14, 0));   // rags
        PartDefinition trail = part(skirt, "trail", 0, 6, 0, 16, 0, 0,
                box(108, 24, -2.5F, 0, -1.5F, 5, 7, 3));   // cloth
        PartDefinition wisp = part(trail, "wisp", 0, 6, 0, 20, 0, 0,
                box(72, 34, -1.5F, 0, -1, 3, 6, 2));   // cloth
        part(wisp, "wisp_end", 0, 5, 0, 16, 0, 0,
                box(120, 12, -2, 0, 0, 4, 7, 0));   // rags
        PartDefinition rightArm = part(body, "right_arm", -4.5F, -6, 0, -64, 0, 8,
                box(46, 15, -1.5F, -1, -1.5F, 3, 8, 3));   // cloth
        PartDefinition rightHand = part(rightArm, "right_hand", 0, 6.5F, 0, -14, 0, 0,
                box(4, 26, -2, -1, -2, 4, 5, 4),   // cloth
                box(96, 18, -1, 3, -1, 2, 3, 2));   // bone
        PartDefinition staff = part(rightHand, "staff", 0, 5, 0, 72, 0, 0,
                box(0, 0, -0.5F, -17, -0.5F, 1, 26, 1),   // haft
                box(82, 34, -0.5F, -17, -6.5F, 1, 1, 6));   // haft
        PartDefinition lantern = part(staff, "lantern", 0, -16, -6, 0, 0, 0,
                box(122, 4, -0.5F, 0, -0.5F, 1, 2, 1),   // haft
                box(108, 34, -2.5F, 2, -2.5F, 5, 1, 5),   // pipe
                box(20, 26, -2, 3, -2, 4, 5, 4),   // light
                box(0, 35, -2.5F, 8, -2.5F, 5, 1, 5));   // pipe
        PartDefinition leftArm = part(body, "left_arm", 4.5F, -6, 0, -36, 0, -14,
                box(96, 24, -1.5F, -1, -1.5F, 3, 8, 3));   // cloth
        PartDefinition leftHand = part(leftArm, "left_hand", 0, 6.5F, 0, -36, 0, 0,
                box(36, 26, -2, -1, -2, 4, 5, 4),   // cloth
                box(120, 19, -1, 3, -1, 2, 2, 2));   // bone
        part(leftHand, "left_fingers", 0, 5, -0.5F, -18, 0, 0,
                box(122, 0, -1.5F, 0, 0, 3, 4, 0));   // fingers
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    protected void live(LanternWraith entity, float swing, float amount, float age, float headYaw, float headPitch) {
        head.yRot += headYaw * 0.8f;
        head.xRot += headPitch * 0.8f;
        body.xRot += amount * 0.25f;
        leftArm.xRot += Mth.sin(age * 0.08f) * 0.08f;
        leftHand.xRot += Mth.sin(age * 0.08f - 0.7f) * 0.1f;
        rightArm.xRot += Mth.sin(age * 0.07f + 2) * 0.04f;
        drift(age, amount);
    }

    /** What hangs follows the air, each part a little after the one above it. */
    private void drift(float age, float amount) {
        float beat = age * 0.11f;
        skirt.xRot += Mth.sin(beat) * 0.06f + amount * 0.2f;
        skirt.zRot += Mth.cos(beat * 0.7f) * 0.05f;
        trail.xRot += Mth.sin(beat - 0.8f) * 0.13f + amount * 0.25f;
        trail.zRot += Mth.cos(beat * 0.7f - 0.8f) * 0.1f;
        wisp.xRot += Mth.sin(beat - 1.6f) * 0.2f + amount * 0.2f;
        wisp.zRot += Mth.cos(beat * 0.7f - 1.6f) * 0.16f;
        wispEnd.xRot += Mth.sin(beat - 2.4f) * 0.3f;
        skirtFront.xRot += Mth.sin(beat - 0.4f) * 0.06f + amount * 0.3f;
        skirtBack.xRot += Mth.sin(beat - 0.6f) * 0.08f + amount * 0.15f;
        veil.xRot += Mth.sin(beat - 0.3f) * 0.06f + amount * 0.35f;
        lantern.xRot += Mth.sin(age * 0.13f) * 0.12f - amount * 0.3f;
        lantern.zRot += Mth.cos(age * 0.1f) * 0.1f;
    }

    @Override
    protected void strike(LanternWraith entity, FoeMove move, float up, float struck, float partial) {
        raised.lay(up);
        if (struck <= 0) {
            return;
        }
        float since = move.elapsed(entity, partial) - move.windup();
        loosed.lay(struck);
        if (since < Volley.TICKS) { // A jerk with each orb.
            float after = Math.max(0, since) % Volley.GAP;
            raised.lay(0.55f * ease(after, 3, Volley.GAP - 1) * struck);
        }
        tired.lay(ease(since, Volley.TICKS + 2, Volley.TICKS + 12) * struck);
    }

    @Override
    protected void stagger(LanternWraith entity, float slumped, float age) {
        slump.lay(slumped);
        head.zRot += Mth.sin(age * 0.3f) * 0.15f * slumped;
    }

    /** There was nobody inside: the robe falls empty and the hat stays on top. */
    @Override
    protected void die(LanternWraith entity, float ticks) {
        slump.lay(ease(ticks, 0, 5));
        float gone = ease(ticks, 4, 16);
        body.yScale = 1 - 0.85f * gone;
        body.xScale = 1 + 0.25f * gone;
        body.zScale = 1 + 0.25f * gone;
        body.y += 17 * gone;
        head.yScale = 1 / body.yScale * 0.9f;
        brim.zRot += 0.3f * gone;
    }

    /** Takes the pose to the middle of its light, as it was last drawn. */
    void toLight(PoseStack pose) {
        for (ModelPart part : toLantern) {
            part.translateAndRotate(pose);
        }
        pose.translate(0, 5.5f / 16, 0);
    }

    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return new Vector3f(0.35f, 2.3f, 0.8f);
    }
}
