package dev.doomforge.folk.client;

import dev.doomforge.folk.core.Gesture;
import dev.doomforge.rival.core.BodyPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Yesca: the tongs come out to work, and the hammer goes to her belt when she needs her hands. */
final class YescaModel extends FolkModel {
    private final ModelPart hammer;
    private final ModelPart beltHammer;
    private final ModelPart tongs;

    YescaModel(ModelPart root) {
        super(root);
        ModelPart hips = root.getChild("hips");
        hammer = hips.getChild("torso").getChild("right_arm").getChild("right_forearm").getChild("tool");
        tongs = leftForearm.getChild("tongs");
        beltHammer = hips.getChild("belt_hammer");
    }

    @Override
    protected boolean wavesRight() {
        return false; // With whatever is in the glove.
    }

    @Override
    protected void dress(Gesture gesture, float at, BodyPose pose, float lean, float sway) {
        hammer.visible = switch (gesture) {
            case STAND, HAMMER, INSPECT, POINT -> true;
            default -> false;
        };
        beltHammer.visible = !hammer.visible && gesture != Gesture.SIT;
        tongs.visible = gesture == Gesture.HAMMER || gesture == Gesture.INSPECT || gesture == Gesture.SMOKE;
        BodyPose.Blade blade = pose.blade();
        turn(hammer, blade.x(), blade.y(), blade.z());
        // The piece lies flat and points ahead, whatever the arm does.
        tongs.xRot = -(lean * Mth.DEG_TO_RAD + leftArm.xRot + leftForearm.xRot);
        tongs.yRot = -leftArm.yRot;
    }
}
