package dev.doomforge.bestiary.client;

import static dev.doomforge.bestiary.client.Pose.key;
import static dev.doomforge.bestiary.client.Pose.pose;
import static dev.doomforge.bestiary.client.Shapes.box;
import static dev.doomforge.bestiary.client.Shapes.part;

import dev.doomforge.bestiary.SlagSentinel;
import dev.doomforge.foe.FoeMove;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** Plates of iron over slag, a furnace on its back, a slab for a shield and an anvil for a hammer. */
final class SlagSentinelModel extends CreatureModel<SlagSentinel> {
    private static final Pose HEAVED = pose(
            key("hips", 0, 14, 0, 0, 0, 1),
            key("body", -26, 16, 0),
            key("head", 16, -20, 0),
            key("right_arm", -172, 6, -10), key("right_fore", -30, 0, 0), key("hammer", -66, 0, 0),
            key("left_arm", -10, 10, 0), key("left_fore", -6, 0, 0),
            key("right_leg", 14, 0, 0), key("left_leg", -16, 0, 0));
    /** The anvil on the ground and the shield dragged aside: this is when it can be hurt from the front. */
    private static final Pose SPENT = pose(
            key("hips", 0, -14, 0, 0, 1.5F, -1),
            key("body", 30, -18, 0),
            key("head", -16, 22, 0),
            key("right_arm", -48, -14, 0), key("right_fore", 4, 0, 0), key("hammer", -158, 0, 0),
            key("left_arm", 34, 0, -42), key("left_fore", 42, 0, 0), key("shield", -20, 0, 0),
            key("right_leg", 22, 0, 0, 0, 0, 1), key("left_leg", -34, 0, 0, 0, 1, -1), key("left_boot", 26, 0, 0),
            key("right_boot", -12, 0, 0));
    private static final Pose SLUMP = pose(
            key("hips", 0, 0, 0, 0, 3, 1),
            key("body", 26, 0, 6),
            key("head", 30, 0, 8),
            key("right_arm", -30, 0, 6), key("right_fore", -4, 0, 0), key("hammer", 14, 0, 0),
            key("left_arm", 18, 0, -26), key("left_fore", 20, 0, 0), key("shield", 10, 0, 0),
            key("right_leg", -40, 0, 4, 0, 1, 0), key("right_boot", 38, 0, 0),
            key("left_leg", 30, 0, -4, 0, 1, 0), key("left_boot", -10, 0, 0));
    private static final Pose KNEELING = pose(
            key("hips", 0, 0, 0, 0, 7, 0),
            key("body", 12, 0, 0),
            key("head", 34, 0, 0),
            key("right_arm", 4, 0, 14), key("right_fore", 10, 0, 0),
            key("left_arm", 20, 0, -20), key("left_fore", 26, 0, 0), key("shield", 0, 0, 0),
            key("right_leg", 74, 0, 0, 0, 8, 0), key("left_leg", 74, 0, 0, 0, 8, 0),
            key("right_boot", 40, 0, 0),
            key("left_boot", 40, 0, 0));
    private static final Pose FALLEN = pose(
            key("hips", 62, 0, 4, 0, 4, -2),
            key("body", 24, 0, 6),
            key("head", 10, 24, 0),
            key("right_arm", -186, 0, -16), key("right_fore", 14, 0, 0), key("hammer", -74, 0, 0),
            key("left_arm", -166, 0, 40), key("left_fore", 58, 0, 0), key("shield", -74, 0, 0),
            key("right_leg", 80, 0, 4, 0, 8, 1), key("left_leg", 84, 0, -6, 0, 8, 1),
            key("right_boot", 40, 0, 0),
            key("left_boot", 30, 0, 0));

    private final ModelPart hips = find("hips");
    private final ModelPart body = find("body");
    private final ModelPart head = find("head");
    private final ModelPart rightArm = find("right_arm");
    private final ModelPart leftArm = find("left_arm");
    private final ModelPart leftFore = find("left_fore");
    private final ModelPart hammer = find("hammer");
    private final ModelPart shield = find("shield");
    private final ModelPart rightLeg = find("right_leg");
    private final ModelPart leftLeg = find("left_leg");
    private final Laid heaved = lay(HEAVED);
    private final Laid spent = lay(SPENT);
    private final Laid slump = lay(SLUMP);
    private final Laid kneeling = lay(KNEELING);
    private final Laid fallen = lay(FALLEN);

    SlagSentinelModel(ModelPart root) {
        super(root, RenderType::entityCutoutNoCull);
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = part(root, "hips", 0, 11, 0, 0, 0, 0,
                box(58, 82, -5.5F, -3, -3.5F, 11, 5, 7),   // iron
                box(68, 57, -3, 1, -4.5F, 6, 5, 1));   // iron
        PartDefinition body = part(hips, "body", 0, -2, 0, 10, 0, 0,
                box(28, 82, -4.5F, -6, -3, 9, 7, 6),   // slag
                box(42, 0, -8, -17, -5.5F, 16, 11, 10),   // iron
                box(0, 60, -5, -14, -7, 10, 7, 2));   // iron
        part(body, "furnace", 0, -11.5F, 4, 0, 0, 0,
                box(88, 68, -5.5F, -5, 0, 11, 10, 4));   // grate
        part(body, "right_pipe", -4, -15, 5.5F, -14, 0, -6,
                box(116, 38, -1.5F, -8, -1.5F, 3, 10, 3));   // pipe
        part(body, "left_pipe", 1.5F, -15, 6, -22, 0, 7,
                box(56, 57, -1.5F, -5, -1.5F, 3, 7, 3));   // pipe
        PartDefinition head = part(body, "head", 0, -16, -4, -6, 0, 0,
                box(0, 71, -3.5F, -4, -4, 7, 7, 7),   // helm
                box(106, 53, -1, -6, -4.5F, 2, 6, 8),   // iron
                box(68, 63, -2.5F, 1, -5, 5, 3, 2));   // iron
        PartDefinition rightArm = part(body, "right_arm", -9.5F, -14, -0.5F, 2, 0, 6,
                box(106, 0, -3, -2, -3, 5, 11, 6));   // slag
        part(rightArm, "right_plate", -1, -2, 0, 0, 0, -14,
                box(84, 38, -4, -3, -4.5F, 7, 6, 9));   // iron
        PartDefinition rightFore = part(rightArm, "right_fore", -0.5F, 8, 0, -22, 0, -4,
                box(34, 42, -3, 0, -3, 6, 9, 6));   // iron
        PartDefinition hammer = part(rightFore, "hammer", 0, 8, -1, 92, 0, 0,
                box(34, 0, -1, -5, -1, 2, 20, 2),   // haft
                box(42, 21, -4, 13, -6.5F, 8, 8, 13),   // anvil
                box(94, 82, -3, 14, -8.5F, 6, 6, 2),   // hot
                box(110, 82, -3, 14, 6.5F, 6, 6, 2));   // hot
        PartDefinition leftArm = part(body, "left_arm", 9.5F, -14, -0.5F, -20, 0, -8,
                box(0, 28, -2, -2, -3, 5, 11, 6));   // slag
        part(leftArm, "left_plate", 1, -2, 0, 0, 0, 16,
                box(84, 21, -3, -4, -5, 8, 7, 10));   // slag
        PartDefinition leftFore = part(leftArm, "left_fore", 0.5F, 8, 0, -58, 0, 4,
                box(58, 42, -3, 0, -3, 6, 9, 6));   // iron
        PartDefinition shield = part(leftFore, "shield", -2, 8, -1, 68, 0, 0,
                box(0, 0, -8, -13, -4, 14, 25, 3));   // shield
        part(shield, "shield_edge", 0, 0, -2.5F, 0, 0, 4,
                box(94, 0, -10, -8, -1, 3, 15, 3),   // slag
                box(22, 28, 5, -11, -1, 3, 13, 3));   // slag
        part(shield, "shield_crown", -1, -12, -2.5F, 0, 0, -7,
                box(0, 85, -5, -4, -1, 9, 5, 2));   // slag
        part(shield, "shield_boss", -1, -1, -4, 0, 0, 45,
                box(28, 71, -3, -3, -2, 6, 6, 3));   // iron
        PartDefinition rightLeg = part(root, "right_leg", -4.5F, 12, 0, 0, 0, 0,
                box(0, 45, -3, 0, -3, 6, 9, 6));   // slag
        part(rightLeg, "right_boot", 0, 8, 0, 0, 0, 0,
                box(24, 57, -3.5F, -1, -5, 7, 5, 9));   // iron
        PartDefinition leftLeg = part(root, "left_leg", 4.5F, 12, 0, 0, 0, 0,
                box(82, 53, -3, 0, -3, 6, 9, 6));   // slag
        part(leftLeg, "left_boot", 0, 8, 0, 0, 0, 0,
                box(56, 68, -3.5F, -1, -5, 7, 5, 9));   // iron
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void live(SlagSentinel entity, float swing, float amount, float age, float headYaw, float headPitch) {
        shield.visible = !entity.broken();
        float beat = swing * 0.55f;
        float breath = Mth.sin(age * 0.07f);
        body.xRot += breath * 0.02f;
        head.yRot += Mth.clamp(headYaw, -0.6f, 0.6f);
        head.xRot += headPitch * 0.6f;
        rightLeg.xRot += Mth.cos(beat) * 0.6f * amount;
        leftLeg.xRot -= Mth.cos(beat) * 0.6f * amount;
        rightLeg.y -= Math.max(0, -Mth.sin(beat)) * 1.8f * amount;
        leftLeg.y -= Math.max(0, Mth.sin(beat)) * 1.8f * amount;
        // Its weight falls on each foot in turn.
        hips.zRot += Mth.sin(beat) * 0.10f * amount;
        hips.y += Math.abs(Mth.cos(beat)) * 0.9f * amount;
        body.yRot += Mth.cos(beat) * 0.12f * amount;
        body.zRot -= Mth.sin(beat) * 0.06f * amount;
        rightArm.xRot -= Mth.cos(beat) * 0.22f * amount;
        hammer.xRot += Mth.cos(beat) * 0.12f * amount + breath * 0.02f;
        leftArm.xRot += breath * 0.025f;
        if (entity.broken()) { // Nothing to hold up any more.
            leftArm.xRot += 0.35f - Mth.cos(beat) * -0.4f * amount;
            leftFore.xRot += 0.7f;
        }
    }

    @Override
    protected void strike(SlagSentinel entity, FoeMove move, float raised, float struck, float partial) {
        heaved.lay(raised);
        spent.lay(struck);
        body.zRot += Mth.sin((entity.tickCount + partial) * 2.1f) * 0.012f * raised; // It weighs.
    }

    @Override
    protected void stagger(SlagSentinel entity, float slumped, float age) {
        slump.lay(slumped);
        head.zRot += Mth.sin(age * 0.3f) * 0.12f * slumped;
    }

    @Override
    protected void die(SlagSentinel entity, float ticks) {
        shield.visible = !entity.broken();
        kneeling.lay(ease(ticks, 0, 6));
        fallen.lay(ease(ticks, 7, 14));
    }

    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return new Vector3f(0.6f, 2.9f, 0);
    }
}
