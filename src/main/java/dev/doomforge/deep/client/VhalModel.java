package dev.doomforge.deep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.deep.Vhal;
import dev.doomforge.deep.core.EndingScript;
import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.deep.core.VhalPhase;
import dev.doomforge.deep.core.VhalPose;
import dev.doomforge.deep.core.VhalPose.Joint;
import dev.doomforge.deep.core.VhalPoser;
import dev.doomforge.deep.core.VhalPoser.Act;
import dev.doomforge.deep.core.VhalStages.Stage;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.client.PosesBlows;
import dev.doomforge.foe.client.StruckPause;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** His body, posed by {@link VhalPoser}. The same boxes serve for his shadow, in another colour. */
final class VhalModel<T extends LivingEntity> extends EntityModel<T> implements PosesBlows {
    /** Ticks to go from one movement to the next without a jump. */
    private static final float BLEND = 4;
    private static final float HIPS_HEIGHT = 4;
    private static final float DOOR = 105;

    /** Pixels of his texture around the camera. */
    private static final float NEAR = 2;
    private final ModelPart root;
    /** From the root to the hand that holds the blade. */
    private final List<ModelPart> toHand;
    private final Map<Joint, ModelPart> joints = new EnumMap<>(Joint.class);
    private final ModelPart hips;
    private final ModelPart apron;
    private final ModelPart beard;
    private final ModelPart hammer;
    private final ModelPart blade;
    private final ModelPart maskLeft;
    private final ModelPart doorRight;
    private final ModelPart doorLeft;
    private final ModelPart belly;
    private final ModelPart chest;
    private final ModelPart head;
    private final ModelPart forge;
    private final VhalPose pose = new VhalPose();
    /** Multiplied with his colours. */
    int tint = -1;
    private float partialTick;

    VhalModel(ModelPart root) {
        this.root = root;
        hips = root.getChild("hips");
        belly = hips.getChild("belly");
        chest = belly.getChild("chest");
        head = chest.getChild("head");
        ModelPart armRight = chest.getChild("arm_right");
        ModelPart foreRight = armRight.getChild("fore_right");
        ModelPart armLeft = chest.getChild("arm_left");
        ModelPart legRight = hips.getChild("leg_right");
        ModelPart legLeft = hips.getChild("leg_left");
        toHand = List.of(root, hips, belly, chest, armRight, foreRight);
        apron = hips.getChild("apron");
        beard = head.getChild("beard");
        hammer = foreRight.getChild("hammer");
        blade = foreRight.getChild("blade");
        maskLeft = head.getChild("mask_left");
        doorRight = chest.getChild("door_right");
        forge = chest.getChild("forge");
        doorLeft = chest.getChild("door_left");
        joints.put(Joint.HIPS, hips);
        joints.put(Joint.BELLY, belly);
        joints.put(Joint.CHEST, chest);
        joints.put(Joint.HEAD, head);
        joints.put(Joint.ARM_RIGHT, armRight);
        joints.put(Joint.FORE_RIGHT, foreRight);
        joints.put(Joint.ARM_LEFT, armLeft);
        joints.put(Joint.FORE_LEFT, armLeft.getChild("fore_left"));
        joints.put(Joint.LEG_RIGHT, legRight);
        joints.put(Joint.SHIN_RIGHT, legRight.getChild("shin_right"));
        joints.put(Joint.LEG_LEFT, legLeft);
        joints.put(Joint.SHIN_LEFT, legLeft.getChild("shin_left"));
    }

    @Override
    public void prepareMobModel(T entity, float walk, float pace, float partial) {
        partialTick = partial;
    }

    @Override
    public void setupAnim(T entity, float walk, float pace, float age, float headYaw, float headPitch) {
        FoeMove move = FoeMove.of(entity);
        if (entity instanceof Vhal vhal) {
            vhal(vhal, move, walk, pace, age, headYaw, headPitch);
        } else {
            VhalPoser.stand(pose, true, age, 0, 0);
            if (move != null) {
                VhalPoser.blow(pose, move.id(), move.raised(entity, partialTick), move.struck(entity, partialTick));
            }
            holds(false, true, false);
        }
        apply();
    }

    private void vhal(Vhal vhal, @Nullable FoeMove move, float walk, float pace, float age, float headYaw, float headPitch) {
        Stage stage = vhal.stage();
        VhalPhase phase = vhal.phase();
        float t = vhal.inStage(partialTick);
        boolean last = phase == VhalPhase.LAST_BLADE;
        boolean guard = false;
        VhalPoser.stand(pose, last, age, walk * 0.55f, Math.min(1, pace * 1.3f));
        switch (stage) {
            case ASLEEP -> VhalPoser.act(pose, Act.HAMMERING, vhal.level().getGameTime() % VhalPoser.BEAT + partialTick, 1);
            case WAKING -> VhalPoser.act(pose, Act.WAKING, t, 1);
            case CHANGING -> VhalPoser.act(pose, phase == VhalPhase.HAMMER ? Act.LIGHTING : Act.DRAWING, t, 1);
            case FALLING -> VhalPoser.act(pose, Act.FALLING, t, 1);
            case FIGHTING -> {
                if (move != null && move.staggered()) {
                    VhalPoser.act(pose, Act.STAGGER, age, move.slumped(vhal, StruckPause.partial(vhal, partialTick)));
                } else if (move != null) {
                    float partial = StruckPause.partial(vhal, partialTick);
                    VhalPoser.blow(pose, move.id(), move.raised(vhal, partial), move.struck(vhal, partial));
                } else {
                    guard = vhal.guards();
                    if (guard) {
                        VhalPoser.act(pose, Act.GUARD, age, 1);
                    }
                    pose.nudge(Joint.HEAD, Mth.clamp(headPitch, -20, 25), Mth.clamp(headYaw, -45, 45), 0);
                }
            }
        }
        blend(vhal.look, move != null ? move : guard ? "guard" : stage, age);
        boolean changing = stage == Stage.CHANGING && phase == VhalPhase.LIT_FORGE;
        boolean given = stage == Stage.FALLING && t > EndingScript.RISE;
        holds(!last && !(changing && t >= VhalPoser.DROPS_HAMMER),
                (last || changing && t >= VhalPoser.GRIPS_BLADE) && !given, !last && !(changing && t >= VhalPoser.BLADE_OUT));
    }

    /** Whatever he was doing, he goes from there to what he does now. */
    private void blend(Vhal.Look look, Object now, float age) {
        if (!now.equals(look.move)) {
            look.before.from(look.shown);
            look.move = now;
            look.since = look.known ? age : age - BLEND;
            look.known = true;
        }
        float share = Mth.clamp((age - look.since) / BLEND, 0, 1);
        if (share < 1) {
            VhalPose to = pose.copy();
            pose.from(look.before).towards(to, share * share * (3 - 2 * share));
        }
        look.shown.from(pose);
    }

    private void holds(boolean hammerSeen, boolean bladeSeen, boolean masked) {
        hammer.visible = hammerSeen;
        blade.visible = bladeSeen;
        maskLeft.visible = masked;
    }

    private void apply() {
        for (Map.Entry<Joint, ModelPart> joint : joints.entrySet()) {
            turn(joint.getValue(), pose.get(joint.getKey(), 0), pose.get(joint.getKey(), 1), pose.get(joint.getKey(), 2));
        }
        ModelPart weapon = hammer.visible ? hammer : blade;
        turn(weapon, pose.get(Joint.WEAPON, 0), pose.get(Joint.WEAPON, 1), pose.get(Joint.WEAPON, 2));
        hips.y = HIPS_HEIGHT + pose.solve();
        hips.z = -pose.ahead();
        doorRight.yRot = DOOR * pose.doors() * Mth.DEG_TO_RAD;
        doorLeft.yRot = -doorRight.yRot;
        apron.xRot = Math.min(0, Math.min(joints.get(Joint.LEG_RIGHT).xRot, joints.get(Joint.LEG_LEFT).xRot)) * 0.8f;
        beard.xRot = -10 * Mth.DEG_TO_RAD;
    }

    private static void turn(ModelPart part, float x, float y, float z) {
        part.xRot = x * Mth.DEG_TO_RAD;
        part.yRot = y * Mth.DEG_TO_RAD;
        part.zRot = z * Mth.DEG_TO_RAD;
    }

    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer out, int light, int overlay, int colour) {
        // Leaning over somebody he may have their eyes inside his chest: then only his arms, his weapon and his legs are seen.
        boolean inside = holdsEye(poses, List.of(root, hips, belly, chest, head), -6, -12, -10, 6, 4, 1)
                || holdsEye(poses, List.of(root, hips, belly, chest), -13, -20, -10, 13, 1, 15)
                || holdsEye(poses, List.of(root, hips, belly), -7.5F, -7, -5, 7.5F, 2, 5);
        trunk(!inside);
        root.render(poses, out, light, overlay, tint == -1 ? colour : FastColor.ARGB32.multiply(colour, tint));
        trunk(true);
    }

    private void trunk(boolean seen) {
        belly.skipDraw = !seen;
        chest.skipDraw = !seen;
        head.visible = seen;
        forge.visible = seen;
        doorRight.visible = seen;
        doorLeft.visible = seen;
    }

    /** The camera, which is where the poses start from, is in that box of the last part of the chain, or almost. */
    private static boolean holdsEye(PoseStack poses, List<ModelPart> chain, float x0, float y0, float z0, float x1, float y1, float z1) {
        poses.pushPose();
        chain.forEach(part -> part.translateAndRotate(poses));
        Vector3f eye = new Matrix4f(poses.last().pose()).invert().transformPosition(new Vector3f()).mul(16);
        poses.popPose();
        return eye.x > x0 - NEAR && eye.x < x1 + NEAR && eye.y > y0 - NEAR && eye.y < y1 + NEAR && eye.z > z0 - NEAR && eye.z < z1 + NEAR;
    }

    /** Only the blade, where his hand has it, as if nothing else were lit. */
    void renderBlade(PoseStack poses, VertexConsumer out, int colour) {
        poses.pushPose();
        toHand.forEach(part -> part.translateAndRotate(poses));
        blade.render(poses, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour);
        poses.popPose();
    }

    /** Over the horn of his mask; for the Judgement, along the blade he holds level. */
    @Nullable
    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        FoeMove move = FoeMove.of(entity);
        return move != null && move.id().equals(VhalBlows.CHARGE) ? new Vector3f(0, 2.7f, 1.3f) : new Vector3f(0.2f, 3.9f, 0.4f);
    }
}
