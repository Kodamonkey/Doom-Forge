package dev.doomforge.rival.client;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.core.StrikeCurve;
import dev.doomforge.rival.Clavo;
import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.Stance;
import javax.annotation.Nullable;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A knight with nothing on straight: the helmet goes after the head a little later, and what is left of the feather after it. */
public class ClavoModel extends KnightModel<Clavo> {
    private static final int REACHES_FOR_IT = 5;

    private final ModelPart scabbard;
    private final ModelPart helm;
    private final ModelPart plume;
    private final ModelPart plumeTip;

    public ClavoModel(ModelPart root) {
        super(root);
        scabbard = hips.getChild("scabbard");
        helm = head.getChild("helm");
        plume = helm.getChild("plume");
        plumeTip = plume.getChild("plume_tip");
    }

    @Override
    protected float bladeLength() {
        return 20;
    }

    @Override
    protected BodyPose standing(Clavo clavo, Stance stance) {
        return switch (stance) {
            case BOASTING -> ClavoPoses.BOASTING;
            case SITTING -> ClavoPoses.SITTING;
            case BROKEN -> ClavoPoses.BROKEN;
            case COURTESY -> ClavoPoses.COURTESY;
            case STARING -> clavo.stanceAge() < REACHES_FOR_IT ? ClavoPoses.IDLE : ClavoPoses.DRAWING;
            case FREE, GUARD, SHINING, AEGIS, STEP, RETREAT, FADING -> clavo.drawn() ? ClavoPoses.READY : ClavoPoses.IDLE;
        };
    }

    @Override
    protected float stride(Clavo clavo, @Nullable FoeMove move, float partial) {
        return ServerConfig.newCore() && move != null && !move.staggered() ? StrikeCurve.stride(move.elapsed(clavo, partial), move.windup()) : 0;
    }

    @Override
    protected void dress(Clavo clavo, BodyPose pose, float moving, float age) {
        super.dress(clavo, pose, moving, age);
        turn(scabbard, pose.feet().drop() * 4.5F, 0, 0); // Level when he sits: it does not go into the ground.
        float shakes = Mth.sin(age * 0.8F) * 4 * moving + Mth.sin(age * 0.07F) * 1.5F;
        turn(helm, 0, shakes * 0.6F, shakes);
        turn(plume, Mth.sin(age * 0.11F) * 3, 0, shakes);
        turn(plumeTip, Mth.sin(age * 0.11F - 0.8F) * 6 + 6 * moving, 0, 0);
    }
}
