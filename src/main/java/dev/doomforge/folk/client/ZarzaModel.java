package dev.doomforge.folk.client;

import dev.doomforge.folk.core.Gesture;
import dev.doomforge.rival.core.BodyPose;
import net.minecraft.client.model.geom.ModelPart;

/** Zarza: her pack is on her back, but when she goes through it. */
final class ZarzaModel extends FolkModel {
    /** Between these ticks of the gesture it is on the ground. */
    private static final float DOWN = 14;
    private static final float UP = 84;

    private final ModelPart pack;
    private final ModelPart groundPack;
    private final ModelPart lantern;
    private final ModelPart scarfEnd;
    private final ModelPart braid;

    ZarzaModel(ModelPart root) {
        super(root);
        ModelPart torso = root.getChild("hips").getChild("torso");
        pack = torso.getChild("pack");
        lantern = pack.getChild("lantern");
        scarfEnd = torso.getChild("scarf_end");
        braid = torso.getChild("braid");
        groundPack = root.getChild("ground_pack");
    }

    @Override
    protected boolean wavesRight() {
        return true;
    }

    @Override
    protected void dress(Gesture gesture, float at, BodyPose pose, float lean, float sway) {
        groundPack.visible = gesture == Gesture.PACK && at > DOWN && at < UP;
        pack.visible = !groundPack.visible;
        turn(lantern, -lean + sway * 2, 0, sway);
        turn(scarfEnd, Math.min(0, -lean) - Math.abs(sway), 0, 0);
        turn(braid, Math.min(0, -lean) - Math.abs(sway) * 0.6F, 0, 0);
    }
}
