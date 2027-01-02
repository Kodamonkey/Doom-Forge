package dev.doomforge.foe.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.anim.core.Joint;
import dev.doomforge.anim.core.Rot;
import dev.doomforge.foe.FoeMove;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Poses a body with two arms and two legs for the blow its mob makes, or for being staggered. The parts of
 * Minecraft's models hang loose, so the head and the arms are carried along with the torso.
 *
 * <p>In a model: call {@link #begin} first in {@code setupAnim} and {@link #end} last.
 */
public final class Biped {
    private static final Gesture.Key SLUMP = new Gesture.Key(30, 0, 42, -26, 0, 5, -26, 0, -5, 10);
    /** The small head and the big head of a child do not turn together. */
    private static final float CHILD_LEAN = 0.35f;
    /** Blocks from the shoulder to the grip, and degrees that a weapon turns there to lie flat: over the hand and round its blade. */
    private static final float GRIP = 0.625f;
    private static final float LAID = 80;
    private static final float ROLLED = 55;

    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final float hips;
    private boolean dirty;
    private FoeMove move;
    /** How flat its weapon is now, from 0 to 1, and on which side it holds it. */
    private float flat;
    private boolean lefty;

    /** @param hips height of the hips in the model, whose y grows downwards; 12 for a common body */
    public Biped(ModelPart head, ModelPart body, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg,
            ModelPart leftLeg, float hips) {
        this.head = head;
        this.body = body;
        this.rightArm = rightArm;
        this.leftArm = leftArm;
        this.rightLeg = rightLeg;
        this.leftLeg = leftLeg;
        this.hips = hips;
    }

    static Biped of(HumanoidModel<?> model, float hips) {
        return new Biped(model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, hips);
    }

    /**
     * Undoes the pose of the last one drawn with this model, and says whether this one needs a pose: then Minecraft's
     * own swing must not show ({@code attackTime = 0}).
     */
    public boolean begin(LivingEntity entity) {
        if (dirty) {
            dirty = false;
            head.resetPose();
            body.resetPose();
            rightArm.resetPose();
            leftArm.resetPose();
            rightLeg.resetPose();
            leftLeg.resetPose();
        }
        flat = 0;
        move = FoeMove.of(entity);
        if (move != null && move.id().equals(FoeMove.BOW)) {
            move = null;
        }
        return move != null;
    }

    /** @param ageInTicks as {@code setupAnim} gets it: the ticks of the entity and the fraction of the current one */
    public void end(LivingEntity entity, float ageInTicks) {
        if (move == null) {
            return;
        }
        dirty = true;
        float partial = StruckPause.partial(entity, Mth.clamp(ageInTicks - entity.tickCount, 0, 1));
        if (move.staggered()) {
            float sway = Mth.sin(ageInTicks * 0.35f) * 3;
            pose(entity, SLUMP, move.slumped(entity, partial), SLUMP, 0, sway);
        } else {
            Gesture gesture = Gesture.of(move.id());
            float raised = move.raised(entity, partial);
            float struck = move.struck(entity, partial);
            pose(entity, gesture.raised(), raised, gesture.struck(), struck, 0);
            flat = gesture.flat() ? Math.min(1, raised + struck) : 0;
        }
    }

    /** For the {@code translateToHand} of a model whose blows may be {@link Gesture#flat}, after its own. */
    void layFlat(HumanoidArm side, PoseStack pose) {
        if (flat > 0 && (side == HumanoidArm.LEFT) == lefty) {
            pose.translate(0, GRIP, 0);
            pose.mulPose(Axis.XP.rotationDegrees(LAID * flat));
            pose.mulPose(Axis.ZP.rotationDegrees(ROLLED * flat * (lefty ? -1 : 1)));
            pose.translate(0, -GRIP, 0);
        }
    }

    private void pose(LivingEntity entity, Gesture.Key a, float wa, Gesture.Key b, float wb, float sway) {
        lefty = entity instanceof Mob mob && mob.getMainArm() == HumanoidArm.LEFT;
        float mirror = lefty ? -1 : 1;
        float rest = Math.max(0, 1 - wa - wb);
        aim(lefty ? leftArm : rightArm, rest, a.armX() * wa + b.armX() * wb, (a.armY() * wa + b.armY() * wb) * mirror,
                (a.armZ() * wa + b.armZ() * wb) * mirror);
        aim(lefty ? rightArm : leftArm, rest, a.offX() * wa + b.offX() * wb, (a.offY() * wa + b.offY() * wb) * mirror,
                (a.offZ() * wa + b.offZ() * wb) * mirror);
        float stride = (a.stride() * wa + b.stride() * wb) * mirror * Mth.DEG_TO_RAD;
        rightLeg.xRot = rightLeg.xRot * rest + stride;
        leftLeg.xRot = leftLeg.xRot * rest - stride;
        head.xRot = head.xRot * (1 - wa * turned(a) - wb * turned(b)) + (a.nod() * wa + b.nod() * wb) * Mth.DEG_TO_RAD;

        float lean = (a.lean() * wa + b.lean() * wb) * (entity.isBaby() ? CHILD_LEAN : 1);
        Rot turn = Rot.ofDegrees(lean, (a.twist() * wa + b.twist() * wb) * mirror, sway * (wa + wb));
        place(body, joint(body).carried(turn, 0, hips, 0));
        place(rightArm, joint(rightArm).carried(turn, 0, hips, 0));
        place(leftArm, joint(leftArm).carried(turn, 0, hips, 0));
        place(head, joint(head).moved(turn, 0, hips, 0));
    }

    /** Whoever lets the head hang no longer looks at anybody. */
    private static float turned(Gesture.Key key) {
        return key.nod() == 0 ? 0 : 1;
    }

    private static void aim(ModelPart arm, float rest, float x, float y, float z) {
        arm.xRot = arm.xRot * rest + x * Mth.DEG_TO_RAD;
        arm.yRot = arm.yRot * rest + y * Mth.DEG_TO_RAD;
        arm.zRot = arm.zRot * rest + z * Mth.DEG_TO_RAD;
    }

    private static Joint joint(ModelPart part) {
        return new Joint(part.x, part.y, part.z, Rot.ofRadians(part.xRot, part.yRot, part.zRot));
    }

    private static void place(ModelPart part, Joint to) {
        float[] angles = to.rot().angles();
        part.setPos(to.x(), to.y(), to.z());
        part.setRotation(angles[0], angles[1], angles[2]);
    }
}
