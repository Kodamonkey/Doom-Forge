package dev.doomforge.ruin.foundry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.doomforge.DoomForge;
import dev.doomforge.ruin.foundry.FoundryDoorEntity;
import dev.doomforge.ruin.foundry.core.DoorShape;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The great door as one slab of iron, with a seal for each crucible. It goes up into the wall. */
final class FoundryDoorRenderer implements BlockEntityRenderer<FoundryDoorEntity> {
    private static final ResourceLocation SLAB = texture("foundry_door");
    private static final ResourceLocation[] SEALS = {texture("foundry_door_left"), texture("foundry_door_right")};
    private static final ResourceLocation WHOLE = texture("foundry_door_whole");
    private static final double HALF_THICK = 0.25;
    private static final double OVER = 0.004;
    /** It is told from the wall also when the lamps beside it are far. */
    private static final int LEAST_LIGHT = 10;
    /** Border of the texture that covers its edges. */
    private static final float EDGE = 8 / 80F;

    FoundryDoorRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public void render(FoundryDoorEntity door, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        if (door.isGone() || door.getLevel() == null) {
            return;
        }
        double time = door.getLevel().getGameTime() + (double) partialTick;
        double opening = door.opening(time);
        double lift = DoorShape.lift(opening);
        double tall = DoorShape.HEIGHT - lift;
        if (tall <= 0.01) {
            return;
        }
        Direction out = door.facing();
        poses.pushPose();
        // The middle of the threshold.
        poses.translate(0.5, 1 - DoorShape.HEIGHT, 0.5);
        PoseStack.Pose pose = poses.last();
        VertexConsumer slab = buffers.getBuffer(RenderType.entityCutoutNoCull(SLAB));
        side(door, pose, slab, out, lift, tall, 0, 255, lightBeside(door, out));
        side(door, pose, slab, out.getOpposite(), lift, tall, 0, 255, lightBeside(door, out.getOpposite()));
        under(pose, slab, out, lift, lightBeside(door, out));
        for (int i = 0; i < SEALS.length; i++) {
            glow(door, pose, buffers, SEALS[i], out, lift, tall, door.seal(i, time));
        }
        if (door.isOpen()) {
            float whole = (float) Math.min(1, Math.max(0, opening / 12));
            glow(door, pose, buffers, WHOLE, out, lift, tall, whole);
            glow(door, pose, buffers, WHOLE, out.getOpposite(), lift, tall, whole);
        }
        poses.popPose();
    }

    private static int lightBeside(FoundryDoorEntity door, Direction side) {
        BlockPos at = door.getBlockPos().relative(side).below(DoorShape.HEIGHT / 2);
        int light = LevelRenderer.getLightColor(door.getLevel(), at);
        return LightTexture.pack(Math.max(LEAST_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
    }

    private static void glow(FoundryDoorEntity door, PoseStack.Pose pose, MultiBufferSource buffers, ResourceLocation texture,
            Direction out, double lift, double tall, float strength) {
        if (strength > 0) {
            side(door, pose, buffers.getBuffer(RenderType.eyes(texture)), out, lift, tall, OVER, Math.round(255 * strength),
                    LightTexture.FULL_BRIGHT);
        }
    }

    /** One of its two faces; what has gone into the wall is not drawn. */
    private static void side(FoundryDoorEntity door, PoseStack.Pose pose, VertexConsumer to, Direction out, double lift,
            double tall, double over, int grey, int light) {
        Vec3 normal = Vec3.atLowerCornerOf(out.getNormal());
        Vec3 right = Vec3.atLowerCornerOf(out.getCounterClockWise().getNormal()).scale(DoorShape.WIDTH);
        Vec3 corner = normal.scale(HALF_THICK + over).subtract(right.scale(0.5)).add(0, lift, 0);
        Face.draw(pose, to, corner, right, new Vec3(0, tall, 0), out, 0, (float) (lift / DoorShape.HEIGHT), 1, 1, grey, light);
    }

    /** Its lower edge, seen while it goes up. */
    private static void under(PoseStack.Pose pose, VertexConsumer to, Direction out, double lift, int light) {
        if (lift <= 0) {
            return;
        }
        Vec3 right = Vec3.atLowerCornerOf(out.getCounterClockWise().getNormal()).scale(DoorShape.WIDTH);
        Vec3 deep = Vec3.atLowerCornerOf(out.getNormal()).scale(2 * HALF_THICK);
        Vec3 corner = right.scale(-0.5).subtract(deep.scale(0.5)).add(0, lift, 0);
        Face.draw(pose, to, corner, right, deep, Direction.DOWN, 0, 1 - EDGE, 1, 1, 255, light);
    }

    @Override
    public AABB getRenderBoundingBox(FoundryDoorEntity door) {
        return new AABB(door.getBlockPos()).inflate(DoorShape.WIDTH / 2.0, 0, DoorShape.WIDTH / 2.0)
                .expandTowards(0, 1 - DoorShape.HEIGHT, 0);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
