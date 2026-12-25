package dev.doomforge.deep.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The boxes of the last smith. Written by {@code tools/art/deep.py}: change them there. */
final class VhalShape {
    private VhalShape() {
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(0, 124).addBox(-8F, -5F, -5.5F, 16F, 7F, 11F)
                .texOffs(68, 189).addBox(-2.5F, -4.5F, -7F, 5F, 5F, 2F), PartPose.offset(0F, 4F, 0F));
        hips.addOrReplaceChild("apron", CubeListBuilder.create()
                .texOffs(164, 142).addBox(-6.5F, 0F, -1F, 13F, 14F, 1F), PartPose.offset(0F, 1F, -5.5F));
        hips.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(112, 175).addBox(-7F, 0F, 0F, 14F, 11F, 1F), PartPose.offset(0F, 1F, 5.5F));
        PartDefinition belly = hips.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(80, 104).addBox(-7.5F, -7F, -5F, 15F, 9F, 10F), PartPose.offset(0F, -3F, 0F));
        PartDefinition chest = belly.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 51).addBox(-12F, -14F, -8F, 24F, 15F, 15F)
                .texOffs(0, 160).addBox(-13F, -15F, -5F, 26F, 4F, 11F)
                .texOffs(142, 175).addBox(-5F, -10F, -8.6F, 10F, 10F, 1F), PartPose.offset(0F, -6F, 0F));
        chest.addOrReplaceChild("door_right", CubeListBuilder.create()
                .texOffs(164, 175).addBox(0F, 0F, -1F, 5F, 10F, 1F), PartPose.offset(-5F, -10F, -8.7F));
        chest.addOrReplaceChild("door_left", CubeListBuilder.create()
                .texOffs(176, 175).addBox(-5F, 0F, -1F, 5F, 10F, 1F), PartPose.offset(5F, -10F, -8.7F));
        PartDefinition forge = chest.addOrReplaceChild("forge", CubeListBuilder.create()
                .texOffs(78, 51).addBox(-10F, -10F, -1F, 20F, 17F, 9F)
                .texOffs(162, 160).addBox(-11F, -12F, -2F, 22F, 3F, 11F), PartPose.offset(0F, -8F, 7F));
        forge.addOrReplaceChild("chimney_right", CubeListBuilder.create()
                .texOffs(198, 81).addBox(-3F, -13F, -3F, 6F, 14F, 6F)
                .texOffs(188, 175).addBox(-3.5F, -15F, -3.5F, 7F, 3F, 7F), PartPose.offset(-5.5F, -11F, 4F));
        forge.addOrReplaceChild("chimney_left", CubeListBuilder.create()
                .texOffs(228, 160).addBox(-2.5F, -8F, -2.5F, 5F, 9F, 5F)
                .texOffs(222, 175).addBox(-3F, -10F, -3F, 6F, 3F, 6F), PartPose.offset(5.5F, -11F, 3F));
        PartDefinition head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(160, 81).addBox(-5F, -9F, -8F, 10F, 12F, 9F)
                .texOffs(20, 175).addBox(-6F, -11F, -7F, 12F, 4F, 9F), PartPose.offset(0F, -13F, -7F));
        head.addOrReplaceChild("mask_right", CubeListBuilder.create()
                .texOffs(130, 104).addBox(-6F, -12F, -10F, 6F, 16F, 3F), PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("mask_left", CubeListBuilder.create()
                .texOffs(148, 104).addBox(0F, -12F, -10F, 6F, 16F, 3F), PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("beard", CubeListBuilder.create()
                .texOffs(18, 189).addBox(-5.5F, 0F, 0F, 3F, 8F, 0F)
                .texOffs(62, 175).addBox(-2.5F, 0F, -0.4F, 3F, 13F, 0F)
                .texOffs(216, 175).addBox(0.5F, 0F, 0F, 3F, 10F, 0F)
                .texOffs(82, 189).addBox(3.2F, 0F, -0.3F, 3F, 7F, 0F), PartPose.offset(0F, 3F, -9F));
        PartDefinition arm_right = chest.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(136, 51).addBox(-6F, -3F, -4.5F, 8F, 15F, 9F)
                .texOffs(204, 51).addBox(-9F, -7F, -7F, 12F, 9F, 14F)
                .texOffs(74, 160).addBox(-10F, -4F, -5F, 2F, 5F, 10F), PartPose.offset(-14F, -9F, 0F));
        PartDefinition fore_right = arm_right.addOrReplaceChild("fore_right", CubeListBuilder.create()
                .texOffs(0, 81).addBox(-5.5F, 0F, -5.5F, 11F, 12F, 11F)
                .texOffs(98, 160).addBox(-6F, 1F, -6F, 12F, 3F, 12F)
                .texOffs(94, 142).addBox(-4.5F, 12F, -5F, 9F, 6F, 10F), PartPose.offset(-2F, 11F, 0F));
        fore_right.addOrReplaceChild("hammer", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-1.5F, -1.5F, -26F, 3F, 3F, 38F)
                .texOffs(166, 0).addBox(-5.5F, -11F, -37F, 11F, 22F, 13F)
                .texOffs(54, 124).addBox(-6F, -5F, -38F, 12F, 3F, 15F)
                .texOffs(108, 124).addBox(-6F, 2F, -38F, 12F, 3F, 15F)
                .texOffs(0, 189).addBox(-2.5F, -2.5F, 11F, 5F, 5F, 4F), PartPose.offset(0F, 15F, 0F));
        fore_right.addOrReplaceChild("blade", CubeListBuilder.create()
                .texOffs(132, 142).addBox(-1.5F, -1.5F, -3F, 3F, 3F, 13F)
                .texOffs(146, 160).addBox(-2.5F, -6F, -6F, 5F, 12F, 3F)
                .texOffs(0, 0).addBox(-1F, -4F, -46F, 2F, 11F, 40F)
                .texOffs(0, 175).addBox(-0.9F, 0F, -54F, 2F, 6F, 8F), PartPose.offset(0F, 15F, 0F));
        PartDefinition arm_left = chest.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(170, 51).addBox(-2F, -3F, -4.5F, 8F, 15F, 9F)
                .texOffs(166, 104).addBox(-2F, -6F, -6F, 10F, 7F, 12F), PartPose.offset(14F, -9F, 0F));
        arm_left.addOrReplaceChild("fore_left", CubeListBuilder.create()
                .texOffs(44, 81).addBox(-5F, 0F, -5F, 10F, 12F, 10F)
                .texOffs(162, 124).addBox(-5F, 11F, -5.5F, 10F, 7F, 11F)
                .texOffs(68, 175).addBox(-5.5F, 3F, -5.5F, 11F, 2F, 11F), PartPose.offset(2F, 11F, 0F));
        PartDefinition leg_right = hips.addOrReplaceChild("leg_right", CubeListBuilder.create()
                .texOffs(84, 81).addBox(-4.5F, -1F, -5F, 9F, 12F, 10F)
                .texOffs(50, 142).addBox(-5.5F, -1F, -4F, 3F, 9F, 8F), PartPose.offset(-5.5F, 0F, 0F));
        leg_right.addOrReplaceChild("shin_right", CubeListBuilder.create()
                .texOffs(0, 104).addBox(-5F, 0F, -5F, 10F, 10F, 10F)
                .texOffs(24, 189).addBox(-4F, -2F, -6.5F, 8F, 5F, 3F)
                .texOffs(204, 124).addBox(-5.5F, 6F, -8F, 11F, 4F, 14F), PartPose.offset(0F, 10F, 0F));
        PartDefinition leg_left = hips.addOrReplaceChild("leg_left", CubeListBuilder.create()
                .texOffs(122, 81).addBox(-4.5F, -1F, -5F, 9F, 12F, 10F)
                .texOffs(72, 142).addBox(2.5F, -1F, -4F, 3F, 9F, 8F), PartPose.offset(5.5F, 0F, 0F));
        leg_left.addOrReplaceChild("shin_left", CubeListBuilder.create()
                .texOffs(40, 104).addBox(-5F, 0F, -5F, 10F, 10F, 10F)
                .texOffs(46, 189).addBox(-4F, -2F, -6.5F, 8F, 5F, 3F)
                .texOffs(0, 142).addBox(-5.5F, 6F, -8F, 11F, 4F, 14F), PartPose.offset(0F, 10F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
