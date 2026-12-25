package dev.doomforge.anim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.HandPose;
import dev.doomforge.anim.core.PartPose;
import java.util.List;
import java.util.Map;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.player.PlayerModelPart;

/**
 * A hand of boxes with fingers that bend, on its forearm, dressed in the skin of the player's own arm. The
 * place it is drawn at is its wrist. Measures are in pixels of the right hand: x from the thumb to the
 * pinky, y along the fingers, z from the palm to the back. The left hand is the same one with x reversed.
 */
public final class HandModel {
    private static final float PIXEL = 1.0F / 16.0F;
    private static final List<FpPart> FINGERS = List.of(FpPart.THUMB, FpPart.INDEX, FpPart.MIDDLE, FpPart.RING,
            FpPart.PINKY);
    /** Keeps a box this far inside its own pixels of the skin, so that no neighbour bleeds in. */
    private static final float INSET = 0.02F;
    /** The second skin layer over the forearm, like a sleeve, and over the hand, where the fingers need room. */
    private static final float SLEEVE = 0.22F;
    private static final float GLOVE = 0.06F;

    /** Slight shades that tell the sides of a finger apart when the light does not. */
    private static final int LIT = 0xFFFFFFFF;
    private static final int PALM = 0xFFFFF7F5;
    private static final int EDGE = 0xFFE0DBDB;

    /**
     * A box and its share of the skin.
     *
     * @param from the side of the thumb, from 0, and {@code to} that of the pinky, up to 1
     * @param low  row of the skin at the wrist's end, and {@code high} at the fingers' end
     */
    private record Box(float x0, float y0, float z0, float x1, float y1, float z1, float from, float to, float low,
            float high) {
        /** Centred, as thick as {@code thick}. */
        static Box of(float width, float y0, float y1, float thick, float from, float to, float low, float high) {
            return new Box(-width / 2, y0, -thick / 2, width / 2, y1, thick / 2, from, to, low, high);
        }
    }

    /** A finger: where it leaves the palm, and its two phalanges. */
    private record Finger(float x, float y, float knuckle, Box near, Box far) {
        static Finger of(int column, float x, float y, float width, float thick, float near, float far) {
            float from = column / 4.0F;
            float to = (column + 1) / 4.0F;
            return new Finger(x, y, near, Box.of(width, -0.25F, near, thick, from, to, 10, 11),
                    Box.of(width - 0.12F, -0.1F, far, thick - 0.12F, from, to, 11, 12));
        }

        float tip() {
            return far.y1;
        }
    }

    // A hair wider than the palm and up to it, or the dark underside of the palm shows as two holes in the wrist.
    private static final Box WIDE_FOREARM = Box.of(4.04F, -12, 0, 3.2F, 0, 1, 0.5F, 10.5F);
    private static final Box SLIM_FOREARM = Box.of(4.04F, -12, 0, 2.7F, 0, 1, 0.5F, 10.5F);
    private static final Box WRIST = Box.of(2.9F, -1.6F, 0.3F, 1.4F, 0.1F, 0.9F, 9.5F, 11);
    private static final Box PALM_BOX = Box.of(4, 0, 3.75F, 1.44F, 0, 1, 8.6F, 12);
    private static final Map<FpPart, Finger> SHAPES = Map.of(
            FpPart.THUMB, Finger.of(0, -1.55F, 0.75F, 1.05F, 1.05F, 1.8F, 1.55F),
            FpPart.INDEX, Finger.of(0, -1.53F, 3.5F, 0.94F, 1.0F, 1.9F, 1.7F),
            FpPart.MIDDLE, Finger.of(1, -0.51F, 3.6F, 0.96F, 1.0F, 2.1F, 1.8F),
            FpPart.RING, Finger.of(2, 0.51F, 3.5F, 0.94F, 1.0F, 1.9F, 1.65F),
            FpPart.PINKY, Finger.of(3, 1.5F, 3.2F, 0.86F, 0.9F, 1.5F, 1.3F));

    private HandModel() {
    }

    public static void draw(PoseStack poses, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            HandPose hand, boolean left) {
        PlayerSkin skin = player.getSkin();
        boolean slim = skin.model() == PlayerSkin.Model.SLIM;
        layer(poses, buffers.getBuffer(RenderType.entityCutoutNoCull(skin.texture())), light, hand,
                ArmSkin.of(left, slim, false), 0, 0);
        if (player.isModelPartShown(left ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE)) {
            layer(poses, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light, hand,
                    ArmSkin.of(left, slim, true), SLEEVE, GLOVE);
        }
    }

    private static void layer(PoseStack poses, VertexConsumer out, int light, HandPose hand, ArmSkin skin,
            float sleeve, float glove) {
        poses.pushPose();
        move(poses, hand.arm(), skin.left());
        box(poses.last(), out, light, skin, skin.width() == 3 ? SLIM_FOREARM : WIDE_FOREARM, sleeve);
        box(poses.last(), out, light, skin, WRIST, glove);
        move(poses, hand.get(FpPart.WRIST), skin.left());
        box(poses.last(), out, light, skin, PALM_BOX, glove);
        for (FpPart part : FINGERS) {
            poses.pushPose();
            Finger finger = SHAPES.get(part);
            knuckle(poses, part, hand, skin.left());
            box(poses.last(), out, light, skin, finger.near, glove);
            joint(poses, part, hand);
            box(poses.last(), out, light, skin, finger.far, glove);
            poses.popPose();
        }
        poses.popPose();
    }

    /** From the wrist to the very end of a finger, with y along it. */
    public static void toTip(PoseStack poses, HandPose hand, FpPart finger, boolean left) {
        move(poses, hand.arm(), left);
        move(poses, hand.get(FpPart.WRIST), left);
        knuckle(poses, finger, hand, left);
        joint(poses, finger, hand);
        poses.translate(0, SHAPES.get(finger).tip() * PIXEL, 0);
    }

    /** From the wrist to the middle of the palm, with -z out of it. */
    public static void toPalm(PoseStack poses, HandPose hand, boolean left) {
        move(poses, hand.arm(), left);
        move(poses, hand.get(FpPart.WRIST), left);
        poses.translate(0, 2 * PIXEL, PALM_BOX.z0 * PIXEL);
    }

    private static void move(PoseStack poses, PartPose p, boolean left) {
        int side = left ? -1 : 1;
        poses.translate(side * p.offX() * PIXEL, p.offY() * PIXEL, p.offZ() * PIXEL);
        poses.mulPose(Axis.ZP.rotationDegrees(side * p.rotZ()));
        poses.mulPose(Axis.YP.rotationDegrees(side * p.rotY()));
        poses.mulPose(Axis.XP.rotationDegrees(p.rotX()));
    }

    private static void knuckle(PoseStack poses, FpPart part, HandPose hand, boolean left) {
        int side = left ? -1 : 1;
        Finger finger = SHAPES.get(part);
        PartPose pose = hand.get(part);
        if (part == FpPart.THUMB) {
            // It leaves the palm sideways, and folds across it instead of down.
            poses.translate(side * finger.x * PIXEL, finger.y * PIXEL, -0.25F * PIXEL);
            poses.mulPose(Axis.ZP.rotationDegrees(side * (38 + pose.rotZ())));
            poses.mulPose(Axis.YP.rotationDegrees(side * -55));
            poses.mulPose(Axis.XP.rotationDegrees(-pose.rotX() * 0.55F));
            return;
        }
        poses.translate(side * finger.x * PIXEL, finger.y * PIXEL, 0);
        // Away from the middle: the index towards the thumb, the others towards the pinky.
        float spread = part == FpPart.INDEX ? pose.rotZ() : -pose.rotZ();
        poses.mulPose(Axis.ZP.rotationDegrees(side * spread));
        poses.mulPose(Axis.XP.rotationDegrees(-pose.rotX()));
    }

    private static void joint(PoseStack poses, FpPart part, HandPose hand) {
        poses.translate(0, SHAPES.get(part).knuckle * PIXEL, 0);
        poses.mulPose(Axis.XP.rotationDegrees(-hand.get(part).rotX()));
    }

    private static void box(PoseStack.Pose at, VertexConsumer out, int light, ArmSkin skin, Box b, float grow) {
        int side = skin.left() ? -1 : 1;
        float thumb = side * (b.x0 - grow) * PIXEL;
        float pinky = side * (b.x1 + grow) * PIXEL;
        float y0 = b.y0 * PIXEL;
        float y1 = (b.y1 + grow) * PIXEL;
        float palm = (b.z0 - grow) * PIXEL;
        float back = (b.z1 + grow) * PIXEL;
        float from = b.from + INSET;
        float to = b.to - INSET;
        float v0 = skin.sideV(b.low + INSET);
        float v1 = skin.sideV(b.high - INSET);

        Face face = new Face(at, out, light);
        float u0 = skin.broadU(false, from);
        float u1 = skin.broadU(false, to);
        face.shade(LIT, 0, 0, 1).at(thumb, y0, back, u0, v0).at(pinky, y0, back, u1, v0).at(pinky, y1, back, u1, v1)
                .at(thumb, y1, back, u0, v1);
        u0 = skin.broadU(true, from);
        u1 = skin.broadU(true, to);
        face.shade(PALM, 0, 0, -1).at(pinky, y0, palm, u1, v0).at(thumb, y0, palm, u0, v0).at(thumb, y1, palm, u0, v1)
                .at(pinky, y1, palm, u1, v1);
        u0 = skin.edgeU(true, INSET);
        u1 = skin.edgeU(true, 1 - INSET);
        face.shade(EDGE, -side, 0, 0).at(thumb, y0, palm, u1, v0).at(thumb, y0, back, u0, v0)
                .at(thumb, y1, back, u0, v1).at(thumb, y1, palm, u1, v1);
        u0 = skin.edgeU(false, INSET);
        u1 = skin.edgeU(false, 1 - INSET);
        face.shade(EDGE, side, 0, 0).at(pinky, y0, back, u0, v0).at(pinky, y0, palm, u1, v0)
                .at(pinky, y1, palm, u1, v1).at(pinky, y1, back, u0, v1);
        u0 = skin.endU(INSET);
        u1 = skin.endU(1 - INSET);
        v0 = skin.endV(from);
        v1 = skin.endV(to);
        face.shade(LIT, 0, 1, 0).at(thumb, y1, back, u0, v0).at(pinky, y1, back, u0, v1).at(pinky, y1, palm, u1, v1)
                .at(thumb, y1, palm, u1, v0);
        face.shade(LIT, 0, -1, 0).at(thumb, y0, palm, u1, v0).at(pinky, y0, palm, u1, v1).at(pinky, y0, back, u0, v1)
                .at(thumb, y0, back, u0, v0);
    }

    /** Writes the corners of one side of a box. */
    private static final class Face {
        private static final float SKIN_SIZE = 64;
        private final PoseStack.Pose pose;
        private final VertexConsumer out;
        private final int light;
        private int color;
        private float nx;
        private float ny;
        private float nz;

        Face(PoseStack.Pose pose, VertexConsumer out, int light) {
            this.pose = pose;
            this.out = out;
            this.light = light;
        }

        Face shade(int color, float nx, float ny, float nz) {
            this.color = color;
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
            return this;
        }

        Face at(float x, float y, float z, float u, float v) {
            out.addVertex(pose, x, y, z).setColor(color).setUv(u / SKIN_SIZE, v / SKIN_SIZE)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
            return this;
        }
    }
}
