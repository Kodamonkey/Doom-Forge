package dev.doomforge.rival.client;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.StrikeCurve;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.RuneKnight;
import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.Stance;
import javax.annotation.Nullable;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** A knight: its sword is at its side until it fights, and then in its hand. */
public class KnightModel<T extends Rival> extends RivalModel<T> {
    static final String SWORD = "sword";
    /** Ticks of staring before the hand goes to the hilt. */
    private static final int REACHES_FOR_IT = 5;

    private final ModelPart sword;
    private final ModelPart sheathed;
    private final ModelPart tassetRight;
    private final ModelPart tassetLeft;
    private final ModelPart skirtBack;

    public KnightModel(ModelPart root) {
        super(root);
        sword = rightForearm.getChild("sword");
        sheathed = hips.getChild("scabbard").getChild("sheathed");
        tassetRight = hips.getChild("tasset_right");
        tassetLeft = hips.getChild("tasset_left");
        skirtBack = hips.getChild("skirt_back");
        chain(SWORD, hips, torso, rightArm, rightForearm, sword);
    }

    @Override
    protected ModelPart blade() {
        return sword;
    }

    @Override
    protected BodyPose standing(T entity, Stance stance) {
        return switch (stance) {
            case GUARD, AEGIS -> RivalPoses.KNIGHT_GUARD;
            case SHINING -> RivalPoses.KNIGHT_SHINING;
            case BROKEN -> RivalPoses.KNIGHT_BROKEN;
            case STEP, RETREAT, FADING -> RivalPoses.STEP;
            case STARING -> entity.stanceAge() < REACHES_FOR_IT ? RivalPoses.KNIGHT_IDLE : RivalPoses.KNIGHT_DRAWING;
            case FREE, COURTESY, BOASTING, SITTING -> entity.drawn() ? RivalPoses.KNIGHT_READY : RivalPoses.KNIGHT_IDLE;
        };
    }

    @Override
    protected float stride(T entity, @Nullable FoeMove move, float partial) {
        return ServerConfig.newCore() && entity instanceof RuneKnight && move != null && !move.staggered()
                ? StrikeCurve.stride(move.elapsed(entity, partial), move.windup()) : 0;
    }

    @Override
    protected void dress(T entity, BodyPose pose, float moving, float age) {
        sword.visible = entity.drawn();
        sheathed.visible = !entity.drawn();
        turn(sword, pose.blade().x(), pose.blade().y(), pose.blade().z());
        turn(tassetRight, Math.min(0, rightLeg.xRot * Mth.RAD_TO_DEG * 0.75F), 0, 0);
        turn(tassetLeft, Math.min(0, leftLeg.xRot * Mth.RAD_TO_DEG * 0.75F), 0, 0);
        turn(skirtBack, Math.max(4, hindmost() * 0.8F), 0, 0);
    }

    /** Beside its head, on the side of the sword: higher up, at sword range, it is under the health bar or off the screen. */
    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        return new Vector3f(0.75F, entity.getBbHeight() - 0.2F, 0);
    }
}
