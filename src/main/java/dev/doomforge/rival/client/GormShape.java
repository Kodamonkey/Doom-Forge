package dev.doomforge.rival.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The boxes of the Anvilbreaker. Written by {@code tools/art/gorm.py}: change them there. */
final class GormShape {
    private GormShape() {
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(144, 35).addBox(-9F, -4F, -7F, 18F, 8F, 13F)
                .texOffs(112, 57).addBox(-10F, -3F, -8F, 20F, 3F, 15F), PartPose.offset(0F, 8F, 0F));
        PartDefinition belly = hips.addOrReplaceChild("belly", CubeListBuilder.create()
                .texOffs(422, 0).addBox(-10F, -7F, -7F, 20F, 9F, 14F), PartPose.offset(0F, -3F, 0F));
        PartDefinition chest = belly.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-15F, -16F, -9F, 30F, 17F, 18F)
                .texOffs(234, 76).addBox(-6F, -11F, -9.6F, 12F, 11F, 1F)
                .texOffs(0, 76).addBox(-12F, -19F, -8F, 24F, 5F, 11F)
                .texOffs(328, 57).addBox(-13F, 0F, -7F, 26F, 4F, 13F), PartPose.offset(0F, -5F, 0F));
        chest.addOrReplaceChild("gate_right", CubeListBuilder.create()
                .texOffs(406, 57).addBox(0F, 0F, -2.4F, 8F, 14F, 3F), PartPose.offset(-8F, -13F, -9.8F));
        chest.addOrReplaceChild("gate_left", CubeListBuilder.create()
                .texOffs(428, 57).addBox(-8F, 0F, -2.4F, 8F, 14F, 3F), PartPose.offset(8F, -13F, -9.8F));
        chest.addOrReplaceChild("cauldron", CubeListBuilder.create()
                .texOffs(96, 0).addBox(-9F, -11F, -7F, 18F, 17F, 15F)
                .texOffs(258, 35).addBox(-10F, -13F, -8F, 20F, 3F, 17F)
                .texOffs(336, 76).addBox(-11F, -8F, -1F, 22F, 4F, 4F), PartPose.offset(2F, -13F, 7F));
        chest.addOrReplaceChild("chains", CubeListBuilder.create()
                .texOffs(428, 35).addBox(-13F, 0F, 1F, 3F, 19F, 0F)
                .texOffs(130, 76).addBox(12F, 0F, 2F, 3F, 14F, 0F), PartPose.offset(0F, -15F, 8F));
        chest.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(182, 57).addBox(-5F, -4F, -8F, 10F, 9F, 9F)
                .texOffs(192, 76).addBox(-6F, -6F, -9F, 12F, 4F, 9F)
                .texOffs(260, 76).addBox(-5.5F, 4F, -8.7F, 11F, 4F, 8F), PartPose.offset(0F, -17F, -8F));
        PartDefinition armRight = chest.addOrReplaceChild("arm_right", CubeListBuilder.create()
                .texOffs(292, 0).addBox(-8F, -3F, -5.5F, 10F, 15F, 11F)
                .texOffs(228, 0).addBox(-13F, -9F, -8F, 16F, 12F, 16F)
                .texOffs(136, 76).addBox(-11F, -16F, -4F, 6F, 8F, 6F)
                .texOffs(298, 76).addBox(-5F, -13F, 1F, 5F, 5F, 5F)
                .texOffs(70, 76).addBox(-15F, -6F, -4F, 4F, 7F, 8F), PartPose.offset(-17F, -11F, 0F));
        armRight.addOrReplaceChild("fore_right", CubeListBuilder.create()
                .texOffs(334, 0).addBox(-6F, 0F, -6F, 12F, 13F, 12F)
                .texOffs(220, 57).addBox(-7F, 3F, -7F, 14F, 4F, 14F)
                .texOffs(206, 35).addBox(-6.5F, 12F, -6.5F, 13F, 8F, 13F), PartPose.offset(-3F, 11F, 0F));
        PartDefinition armLeft = chest.addOrReplaceChild("arm_left", CubeListBuilder.create()
                .texOffs(382, 0).addBox(-2F, -3F, -5F, 10F, 15F, 10F)
                .texOffs(0, 35).addBox(-2F, -6F, -7F, 12F, 8F, 14F)
                .texOffs(450, 57).addBox(8F, -8F, -5F, 3F, 7F, 10F), PartPose.offset(17F, -11F, 0F));
        armLeft.addOrReplaceChild("fore_left", CubeListBuilder.create()
                .texOffs(434, 35).addBox(-5F, 0F, -5F, 10F, 9F, 10F, new CubeDeformation(-0.2F))
                .texOffs(276, 57).addBox(-6F, 6F, -7F, 12F, 4F, 14F)
                .texOffs(94, 76).addBox(-4F, 9F, -5F, 8F, 5F, 10F)
                .texOffs(162, 0).addBox(-6.5F, 13F, -11F, 13F, 9F, 20F)
                .texOffs(160, 76).addBox(-4F, 14F, -19F, 8F, 6F, 8F)
                .texOffs(318, 76).addBox(-2F, 14.5F, -24F, 4F, 4F, 5F), PartPose.offset(3F, 11F, 0F));
        PartDefinition legRight = hips.addOrReplaceChild("leg_right", CubeListBuilder.create()
                .texOffs(52, 35).addBox(-5.5F, -1F, -6F, 11F, 10F, 12F), PartPose.offset(-6.5F, 0F, 0F));
        legRight.addOrReplaceChild("shin_right", CubeListBuilder.create()
                .texOffs(332, 35).addBox(-6F, 0F, -6F, 12F, 8F, 12F)
                .texOffs(0, 57).addBox(-6.5F, 4F, -9F, 13F, 4F, 15F), PartPose.offset(0F, 8F, 0F));
        PartDefinition legLeft = hips.addOrReplaceChild("leg_left", CubeListBuilder.create()
                .texOffs(98, 35).addBox(-5.5F, -1F, -6F, 11F, 10F, 12F), PartPose.offset(6.5F, 0F, 0F));
        legLeft.addOrReplaceChild("shin_left", CubeListBuilder.create()
                .texOffs(380, 35).addBox(-6F, 0F, -6F, 12F, 8F, 12F)
                .texOffs(56, 57).addBox(-6.5F, 4F, -9F, 13F, 4F, 15F), PartPose.offset(0F, 8F, 0F));
        return LayerDefinition.create(mesh, 512, 256);
    }
}
