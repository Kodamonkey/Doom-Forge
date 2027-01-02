package dev.doomforge.rival.client;

import dev.doomforge.foe.FoeMove;
import dev.doomforge.rival.Ysra;
import dev.doomforge.rival.core.ArcanistBlows;
import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.rival.core.YsraBlows;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** Ysra: she does not walk, her needles open when she fights, and she goes away as a thread. */
final class YsraModel extends RivalModel<Ysra> {
    private static final int NEEDLES = 5;
    /** Pixels between the floor and what would be her feet. */
    private static final float HOVERS = 4;
    private static final float FLOOR = 24;

    private final ModelPart[] needles = new ModelPart[NEEDLES];
    private final ModelPart skirtFront;
    private final ModelPart skirtBack;
    private final ModelPart skirtRight;
    private final ModelPart skirtLeft;
    private final ModelPart fallRight;
    private final ModelPart fallLeft;
    private final ModelPart lace;
    private final ModelPart veilRight;
    private final ModelPart veilLeft;
    private final ModelPart veilHigh;

    YsraModel(ModelPart root) {
        super(root);
        ModelPart halo = torso.getChild("halo");
        for (int i = 0; i < NEEDLES; i++) {
            needles[i] = halo.getChild("needle_" + (i + 1));
        }
        skirtFront = hips.getChild("skirt_front");
        skirtBack = hips.getChild("skirt_back");
        skirtRight = hips.getChild("skirt_right");
        skirtLeft = hips.getChild("skirt_left");
        fallRight = rightForearm.getChild("fall_right");
        fallLeft = leftForearm.getChild("fall_left");
        lace = head.getChild("lace");
        veilRight = head.getChild("veil_right");
        veilLeft = head.getChild("veil_left");
        veilHigh = head.getChild("peak").getChild("veil_high");
    }

    @Override
    protected BodyPose standing(Ysra ysra, Stance stance) {
        if (dying > 0) {
            return SwornPoses.YSRA_DYING;
        }
        return switch (stance) {
            case GUARD, SHINING, AEGIS -> SwornPoses.YSRA_AEGIS;
            case BROKEN -> RivalPoses.STAGGERED;
            case STEP -> RivalPoses.STEP;
            case RETREAT, FADING -> SwornPoses.YSRA_FADING;
            case STARING -> SwornPoses.YSRA_WAKES;
            case FREE, COURTESY, BOASTING, SITTING -> ysra.drawn() ? SwornPoses.YSRA_READY : SwornPoses.YSRA_IDLE;
        };
    }

    @Override
    protected void dress(Ysra ysra, BodyPose pose, float moving, float age) {
        float partial = age - ysra.tickCount;
        float slow = Mth.sin(age * 0.07F);
        hips.y += slow * 0.8F - HOVERS;
        float open = ysra.opened(partial) * (1 - dying);
        for (int i = 0; i < NEEDLES; i++) {
            float side = i - (NEEDLES - 1) / 2F;
            float breath = Mth.sin(age * 0.07F + i * 0.9F);
            turn(needles[i], Mth.lerp(open, -6, 8), 0,
                    Mth.lerp(open, 180 + side * 9, side * 38 + (side == 0 ? 0 : breath * 2.5F)));
        }
        // Her clothes trail behind wherever she goes.
        float forward = moving * 20;
        turn(skirtFront, -11 + forward * 0.8F + slow, 0, 0);
        turn(skirtBack, 22 + forward - slow, 0, 0);
        turn(skirtRight, forward * 0.6F, 0, 2 * slow);
        turn(skirtLeft, forward * 0.6F, 0, -2 * slow);
        float lean = torso.xRot * Mth.RAD_TO_DEG;
        hang(fallRight, rightArm, rightForearm, lean, forward + 3 * slow);
        hang(fallLeft, leftArm, leftForearm, lean, forward - 3 * slow);
        float nod = head.xRot * Mth.RAD_TO_DEG;
        turn(lace, -Math.max(0, nod + lean) * 0.8F + slow, 0, 0);
        turn(veilRight, -nod * 0.8F - lean * 0.6F + forward, 0, 1.5F * slow);
        turn(veilLeft, -nod * 0.8F - lean * 0.6F + forward, 0, -1.5F * slow);
        turn(veilHigh, forward + 2 * slow, 0, 0);
        shape(ysra.folded(partial));
    }

    /** What falls from her sleeve, straight down. */
    private static void hang(ModelPart fall, ModelPart arm, ModelPart forearm, float lean, float sway) {
        turn(fall, -(lean + (arm.xRot + forearm.xRot) * Mth.RAD_TO_DEG) + sway, 0, -arm.zRot * Mth.RAD_TO_DEG);
    }

    /** Drawn out into a thread on her way elsewhere, and then nothing; dying, she comes down like cloth with nobody in it. */
    private void shape(float folded) {
        float down = dying * dying * (3 - 2 * dying);
        float thin = Math.max(0.02F, 1 - folded);
        ModelPart all = root();
        all.visible = folded < 1;
        all.xScale = thin * (1 + 0.35F * down);
        all.zScale = thin * (1 + 0.35F * down);
        all.yScale = (1 + 0.35F * folded) * Math.max(0.04F, 1 - down);
        all.y = FLOOR * (1 - all.yScale) + HOVERS * down;
    }

    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        FoeMove move = FoeMove.of(entity);
        if (move == null || !(entity instanceof Ysra ysra)) {
            return null;
        }
        return switch (move.id()) {
            case ArcanistBlows.CHARGED, YsraBlows.DARK -> locate(ysra, "right_hand", 0, 11, 0)
                    .add(locate(ysra, "left_hand", 0, 11, 0)).mul(0.5F);
            case ArcanistBlows.REPULSION -> locate(ysra, "chest", 0, -9, -8);
            default -> locate(ysra, "right_hand", 0, 10.5F, 0);
        };
    }
}
