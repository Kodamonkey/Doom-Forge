package dev.doomforge.rival.client;

import dev.doomforge.foe.FoeMove;
import dev.doomforge.rival.Rival;
import dev.doomforge.rival.core.ArcanistBlows;
import dev.doomforge.rival.core.BodyPose;
import dev.doomforge.rival.core.Stance;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/** An arcanist: the circle of its spells is in its hands, and its robe follows its steps. */
public class ArcanistModel<T extends Rival> extends RivalModel<T> {
    private final ModelPart skirtFront;
    private final ModelPart skirtBack;
    private final ModelPart skirtRight;
    private final ModelPart skirtLeft;
    private final ModelPart sashEnd;
    private final ModelPart book;
    private final ModelPart hoodTip;

    public ArcanistModel(ModelPart root) {
        super(root);
        skirtFront = hips.getChild("skirt_front");
        skirtBack = hips.getChild("skirt_back");
        skirtRight = hips.getChild("skirt_right");
        skirtLeft = hips.getChild("skirt_left");
        sashEnd = hips.getChild("sash_end");
        book = hips.getChild("book");
        hoodTip = head.getChild("hood_back").getChild("hood_tip");
    }

    @Override
    protected BodyPose standing(T entity, Stance stance) {
        return switch (stance) {
            case GUARD, SHINING, AEGIS -> RivalPoses.ARCANIST_AEGIS;
            case BROKEN -> RivalPoses.STAGGERED;
            case STEP -> RivalPoses.STEP;
            case RETREAT, FADING -> RivalPoses.ARCANIST_LEAP;
            case STARING, FREE, COURTESY, BOASTING, SITTING -> entity.drawn() ? RivalPoses.ARCANIST_READY : RivalPoses.ARCANIST_IDLE;
        };
    }

    @Override
    protected void dress(T entity, BodyPose pose, float moving, float age) {
        float ahead = Math.min(-3, foremost() * 0.8F);
        float behind = Math.max(4, hindmost() * 0.9F + 4);
        float sway = Mth.sin(age * 0.1F) * 1.5F;
        turn(skirtFront, ahead, 0, 0);
        turn(skirtBack, behind, 0, 0);
        turn(sashEnd, ahead - 1 - Math.abs(sway), 0, sway);
        turn(skirtRight, 0, 0, 4 * moving);
        turn(skirtLeft, 0, 0, -4 * moving);
        turn(book, 0, 0, -sway - 3 * moving);
        turn(hoodTip, sway + 6 * moving, 0, 0);
    }

    @Override
    public Vector3f cueSpot(LivingEntity entity) {
        FoeMove move = FoeMove.of(entity);
        if (move == null || !(entity instanceof Rival)) {
            return null;
        }
        @SuppressWarnings("unchecked")
        T own = (T) entity;
        return switch (move.id()) {
            case ArcanistBlows.CHARGED -> locate(own, "right_hand", 0, 9, 0)
                    .add(locate(own, "left_hand", 0, 9, 0)).mul(0.5F);
            case ArcanistBlows.REPULSION -> locate(own, "chest", 0, -9, -8);
            default -> locate(own, "right_hand", 0, 8.5F, 0);
        };
    }
}
