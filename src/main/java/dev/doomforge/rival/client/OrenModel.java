package dev.doomforge.rival.client;

import dev.doomforge.rival.Oren;
import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.Stance;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** Oren: the sword never leaves his hand, and the banner stands up whatever his back does. */
final class OrenModel extends RivalModel<Oren> {
    /** Ticks of the salute before the sword goes up. */
    private static final int LIFTS_IT = 10;

    private final ModelPart sword;
    private final ModelPart links;
    private final ModelPart tabard;
    private final ModelPart skirtBack;
    private final ModelPart fauldRight;
    private final ModelPart fauldLeft;
    private final ModelPart pole;
    private final ModelPart banner;
    private final ModelPart bannerLow;

    OrenModel(ModelPart root) {
        super(root);
        sword = rightForearm.getChild(KnightModel.SWORD);
        links = rightForearm.getChild("links");
        tabard = hips.getChild("tabard_front");
        skirtBack = hips.getChild("skirt_back");
        fauldRight = hips.getChild("fauld_right");
        fauldLeft = hips.getChild("fauld_left");
        pole = torso.getChild("pole");
        banner = pole.getChild("yard").getChild("banner");
        bannerLow = banner.getChild("banner_low");
        chain(KnightModel.SWORD, hips, torso, rightArm, rightForearm, sword);
    }

    @Override
    protected ModelPart blade() {
        return sword;
    }

    @Override
    protected float bladeLength() {
        return 28;
    }

    @Override
    protected BodyPose standing(Oren oren, Stance stance) {
        if (dying > 0) {
            return SwornPoses.OREN_DYING;
        }
        return switch (stance) {
            case GUARD, AEGIS -> SwornPoses.OREN_GUARD;
            case SHINING -> SwornPoses.OREN_SALUTE;
            case BROKEN -> SwornPoses.OREN_BROKEN;
            case STEP, RETREAT, FADING -> RivalPoses.STEP;
            case STARING -> oren.stanceAge() < LIFTS_IT ? SwornPoses.OREN_IDLE : SwornPoses.OREN_SALUTE;
            case COURTESY, BOASTING, SITTING -> SwornPoses.OREN_COURTESY;
            case FREE -> !oren.drawn() ? SwornPoses.OREN_IDLE : oren.sworn() ? SwornPoses.OREN_SWORN : SwornPoses.OREN_READY;
        };
    }

    @Override
    protected void dress(Oren oren, BodyPose pose, float moving, float age) {
        turn(sword, pose.blade().x(), pose.blade().y(), pose.blade().z());
        // The chain hangs down however he holds the arm.
        float pitch = (torso.xRot + rightArm.xRot + rightForearm.xRot) * Mth.RAD_TO_DEG;
        turn(links, -pitch + 4 * Mth.sin(age * 0.17F) + 14 * moving, 0, 0);
        turn(tabard, Math.min(-2, foremost() * 0.8F), 0, 0);
        turn(skirtBack, Math.max(4, hindmost() * 0.8F), 0, 0);
        turn(fauldRight, Math.min(0, rightLeg.xRot * Mth.RAD_TO_DEG * 0.4F), 0, 0);
        turn(fauldLeft, Math.min(0, leftLeg.xRot * Mth.RAD_TO_DEG * 0.4F), 0, 0);
        float lean = torso.xRot * Mth.RAD_TO_DEG;
        float fly = 16 * moving + 9 * dying;
        // The last thing that comes down is what he swore under.
        float falls = Mth.clamp((dying - 0.45F) / 0.45F, 0, 1);
        turn(pole, -lean * 0.7F, 0, 78 * falls * falls);
        turn(banner, 4 - lean * 0.3F + fly + 3 * Mth.sin(age * 0.08F), 0, 0);
        turn(bannerLow, 3 + fly * 0.6F + 5 * Mth.sin(age * 0.08F - 1.1F), 0, 0);
    }

    /** Beside his head, on the side of the sword: higher up, at sword range, it is under the health bar or off the screen. */
    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return new Vector3f(0.95F, entity.getBbHeight() - 0.1F, 0);
    }
}
