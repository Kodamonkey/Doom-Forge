package dev.doomforge.mobility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The wings of the ash glide: two bones each, with flat feathers that open like a fan. The textures come from
 * tools/art/moves.py. Model space as in the player's: pixels, x to the player's left, y down from the neck, z
 * backwards.
 */
final class AshWings {
    private static final RenderType ASH = RenderType.entityCutout(texture("ash_wings"));
    private static final RenderType EMBERS = RenderType.eyes(texture("ash_wings_embers"));

    private static final int BONE = 9;
    private static final int SECONDARIES = 3;
    private static final int COVERTS = 2;
    private static final int PRIMARIES = 5;
    /** Between one feather and the next, so that they overlap without flickering. */
    private static final float LAYER = 0.22F;

    private final Wing left;
    private final Wing right;

    AshWings() {
        MeshDefinition mesh = new MeshDefinition();
        wing(mesh.getRoot(), "left", 1);
        wing(mesh.getRoot(), "right", -1);
        ModelPart root = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        left = new Wing(root.getChild("left"), 1);
        right = new Wing(root.getChild("right"), -1);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/entity/" + name + ".png");
    }

    private static void wing(PartDefinition root, String name, int side) {
        boolean mirror = side < 0;
        PartDefinition arm = root.addOrReplaceChild(name, CubeListBuilder.create().mirror(mirror).texOffs(0, 36)
                .addBox(mirror ? -BONE : 0, -1, -1, BONE, 2, 2), PartPose.offset(side * 1.5F, 2.5F, 2.8F));
        for (int i = 0; i < SECONDARIES; i++) {
            arm.addOrReplaceChild("secondary" + i, CubeListBuilder.create().mirror(mirror).texOffs(12 * (i % 2), 20)
                    .addBox(-3, 0, 0, 6, 15, 0), PartPose.offset(side * (1.5F + 3.2F * i), 0.4F, LAYER * i));
        }
        for (int i = 0; i < COVERTS; i++) {
            arm.addOrReplaceChild("covert" + i, CubeListBuilder.create().mirror(mirror).texOffs(24 + 10 * i, 20)
                    .addBox(-2.5F, 0, 0, 5, 9, 0), PartPose.offset(side * (3 + 4.2F * i), -0.6F, 1.1F + LAYER * i));
        }
        PartDefinition hand = arm.addOrReplaceChild("hand", CubeListBuilder.create().mirror(mirror).texOffs(0, 41)
                .addBox(mirror ? -BONE : 0, -0.5F, -0.5F, BONE, 1, 1), PartPose.offset(side * (BONE - 0.4F), 0, 0));
        for (int i = 0; i < PRIMARIES; i++) {
            hand.addOrReplaceChild("primary" + i, CubeListBuilder.create().mirror(mirror).texOffs(10 * (i % 3), 0)
                    .addBox(-2.5F, 0, 0, 5, 20, 0), PartPose.offset(side * (0.4F + 2.05F * i), 0.2F, LAYER * (i + 1)));
        }
    }

    /**
     * @param open 0 folded to 1 open
     * @param beat -1 down to 1 up: how the air moves them
     */
    void draw(PoseStack poses, MultiBufferSource buffers, int light, float open, float beat) {
        left.draw(poses, buffers, light, open, beat);
        right.draw(poses, buffers, light, open, beat);
    }

    /**
     * From between them, in view space: each one reaches forward past its edge of the view, so that only the
     * outer feathers show.
     */
    void drawAround(PoseStack poses, MultiBufferSource buffers, int light, float open, float beat) {
        for (Wing wing : new Wing[] {left, right}) {
            poses.pushPose();
            poses.translate(-wing.side * (1.35F + 0.6F * (1 - open)), -0.4F, -0.2F);
            poses.mulPose(Axis.ZP.rotationDegrees(180));
            poses.mulPose(Axis.YP.rotationDegrees(wing.side * 100));
            poses.mulPose(Axis.ZP.rotationDegrees(wing.side * -12));
            wing.draw(poses, buffers, light, open, beat);
            poses.popPose();
        }
    }

    private static final class Wing {
        private final ModelPart arm;
        private final ModelPart hand;
        private final ModelPart[] secondaries = new ModelPart[SECONDARIES];
        private final ModelPart[] primaries = new ModelPart[PRIMARIES];
        private final int side;

        Wing(ModelPart arm, int side) {
            this.arm = arm;
            this.side = side;
            hand = arm.getChild("hand");
            for (int i = 0; i < SECONDARIES; i++) {
                secondaries[i] = arm.getChild("secondary" + i);
            }
            for (int i = 0; i < PRIMARIES; i++) {
                primaries[i] = hand.getChild("primary" + i);
            }
        }

        void draw(PoseStack poses, MultiBufferSource buffers, int light, float open, float beat) {
            pose(open, beat);
            arm.render(poses, buffers.getBuffer(ASH), light, OverlayTexture.NO_OVERLAY);
            arm.render(poses, buffers.getBuffer(EMBERS), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }

        /** Angles of the left wing, in degrees; the right one is its mirror. */
        private void pose(float open, float beat) {
            float size = Mth.lerp(open, 0.35F, 1);
            arm.xScale = arm.yScale = arm.zScale = size;
            turn(arm, 10, Mth.lerp(open, -55, -16), Mth.lerp(open, 70, -30) - 5 * beat);
            turn(hand, 0, Mth.lerp(open, -20, -8), Mth.lerp(open, 25, 22) - 7 * beat);
            for (int i = 0; i < SECONDARIES; i++) {
                turn(secondaries[i], 0, 0, Mth.lerp(open, -40, 22 - 6 * i));
            }
            for (int i = 0; i < PRIMARIES; i++) {
                float spread = i / (PRIMARIES - 1.0F);
                turn(primaries[i], 0, 0, Mth.lerp(open, -60, -2 - 66 * spread) + 3 * beat * spread);
            }
        }

        private void turn(ModelPart part, float x, float y, float z) {
            part.setRotation(x * Mth.DEG_TO_RAD, side * y * Mth.DEG_TO_RAD, side * z * Mth.DEG_TO_RAD);
        }
    }
}
