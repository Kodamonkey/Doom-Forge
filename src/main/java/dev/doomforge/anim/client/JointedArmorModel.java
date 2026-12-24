package dev.doomforge.anim.client;

import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;

/** Armor that bends with the elbows and knees of {@link AnimatedPlayerModel}. */
public final class JointedArmorModel extends HumanoidArmorModel<AbstractClientPlayer> {
    final Limb rightArmLimb;
    final Limb leftArmLimb;
    final Limb rightLegLimb;
    final Limb leftLegLimb;

    /** {@code grow} is 1 for the outer armor and 0.5 for leggings. */
    public JointedArmorModel(ModelPart root, float grow) {
        super(JointedMesh.armor(root, grow));
        rightArmLimb = new Limb(rightArm);
        leftArmLimb = new Limb(leftArm);
        rightLegLimb = new Limb(rightLeg);
        leftLegLimb = new Limb(leftLeg);
    }
}
