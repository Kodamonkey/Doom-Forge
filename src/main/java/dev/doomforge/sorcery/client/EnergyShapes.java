package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Shapes made of light: no texture, always bright, colour as 0xRRGGBB and strength from 0 to 1. They work
 * wherever the camera is at the origin of the pose: in the world and in the first-person hand. None of
 * them hides what is behind, so draw the far ones first.
 */
public final class EnergyShapes {
    /** Adds light to what is behind it. Pale over a bright sky: put a {@link #BODY} under what needs its own colour. */
    public static final RenderType GLOW = type("doomforge_glow", RenderStateShard.LIGHTNING_TRANSPARENCY);
    /** Covers what is behind it. */
    public static final RenderType BODY = type("doomforge_energy_body", RenderStateShard.TRANSLUCENT_TRANSPARENCY);

    private static final int ROWS = 9;
    private static final int COLUMNS = 40;
    private static final int RING_PIECES = 48;
    private static final int HALO_PIECES = 24;
    private static final int TAIL_PIECES = 8;
    private static final int CRESCENT_PIECES = 20;
    /** Where the bright line of a ribbon is, from its inner edge to the outer one. */
    private static final float RIBBON_LINE = 0.8F;
    /** Pieces of a lightning arc: a power of two, because it is bent by halves. */
    private static final int ARC_PIECES = 16;

    /** Which part of a ring to draw, so that a sphere can go in between. */
    public enum Part {
        WHOLE, BEHIND, IN_FRONT
    }

    private EnergyShapes() {
    }

    private static RenderType type(String name, RenderStateShard.TransparencyStateShard transparency) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                        .setTransparencyState(transparency)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .createCompositeState(false));
    }

    /**
     * The part of a sphere that the camera sees. Built around the line of sight, so its outline is a true
     * circle from any distance. Nothing if the camera is inside.
     *
     * @param centre strength where the surface faces the camera
     * @param rim    strength at its edge, as in a bubble
     */
    public static void sphere(PoseStack poses, MultiBufferSource buffers, RenderType type, int rgb, float radius,
            float centre, float rim) {
        View view = View.of(poses, radius);
        if (view == null) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(type);
        float edge = (float) Math.acos(view.radius / view.distance);
        for (int row = 0; row < ROWS; row++) {
            float near = edge * row / ROWS;
            float far = edge * (row + 1) / ROWS;
            view.band(out, near, view.radius * Mth.sin(near), far, view.radius * Mth.sin(far), rgb,
                    shade(view, near, centre, rim), shade(view, far, centre, rim));
        }
    }

    private static float shade(View view, float angle, float centre, float rim) {
        float up = view.distance - view.radius * Mth.cos(angle);
        float across = view.radius * Mth.sin(angle);
        float facing = (up * Mth.cos(angle) - across * Mth.sin(angle)) / (float) Math.sqrt(up * up + across * across);
        float turned = 1 - Math.max(0, facing);
        return Mth.lerp(turned * turned, centre, rim);
    }

    /** Light that spills over the outline of a sphere: brightest on it, gone {@code width} further out. */
    public static void corona(PoseStack poses, MultiBufferSource buffers, int rgb, float radius, float width,
            float strength) {
        View view = View.of(poses, radius);
        if (view == null) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(GLOW);
        float edge = (float) Math.acos(view.radius / view.distance);
        float outline = view.radius * Mth.sin(edge);
        float spill = view.radius * width / radius;
        view.band(out, edge, outline, edge, outline + spill * 0.3F, rgb, strength, strength * 0.4F);
        view.band(out, edge, outline + spill * 0.3F, edge, outline + spill, rgb, strength * 0.4F, 0);
        view.band(out, edge, outline, edge, outline - spill * 0.5F, rgb, strength, 0);
    }

    /** A sphere as the camera sees it: how far, how big, and the axes around the line of sight. */
    private record View(Vector3f centre, float distance, float radius, Vector3f towards, Vector3f right, Vector3f up) {
        /** Null from inside, or so close that nothing of its outline is in sight. */
        static View of(PoseStack poses, float radius) {
            Matrix4f pose = poses.last().pose();
            Vector3f centre = pose.transformPosition(new Vector3f());
            float distance = centre.length();
            float seen = radius * pose.transformDirection(new Vector3f(1, 0, 0)).length();
            if (distance <= seen * 1.02F) {
                return null;
            }
            Vector3f towards = new Vector3f(centre).div(-distance);
            Vector3f right = across(centre);
            return new View(centre, distance, seen, towards, right, new Vector3f(right).cross(towards));
        }

        /** Between two circles around the line of sight, each at its angle on the sphere and with its own size. */
        void band(VertexConsumer out, float fromAngle, float fromSize, float toAngle, float toSize, int rgb,
                float fromStrength, float toStrength) {
            for (int i = 0; i < COLUMNS; i++) {
                float a = Mth.TWO_PI * i / COLUMNS;
                float b = Mth.TWO_PI * (i + 1) / COLUMNS;
                vertex(out, point(fromAngle, fromSize, a), rgb, fromStrength);
                vertex(out, point(toAngle, toSize, a), rgb, toStrength);
                vertex(out, point(toAngle, toSize, b), rgb, toStrength);
                vertex(out, point(fromAngle, fromSize, b), rgb, fromStrength);
            }
        }

        private Vector3f point(float angle, float size, float around) {
            return new Vector3f(centre).fma(radius * Mth.cos(angle), towards)
                    .fma(size * Mth.cos(around), right).fma(size * Mth.sin(around), up);
        }
    }

    /** A soft round glow that always faces the camera. */
    public static void halo(PoseStack poses, MultiBufferSource buffers, int rgb, float radius, float strength) {
        Matrix4f pose = poses.last().pose();
        Vector3f centre = pose.transformPosition(new Vector3f());
        float scale = pose.transformDirection(new Vector3f(1, 0, 0)).length();
        Vector3f right = across(centre).mul(radius * scale);
        Vector3f up = new Vector3f(right).cross(new Vector3f(centre).normalize());
        VertexConsumer out = buffers.getBuffer(GLOW);
        // Falls quickly at first and then slowly, like light in mist.
        disc(out, centre, right, up, 0, 0.45F, rgb, strength, strength * 0.3F);
        disc(out, centre, right, up, 0.45F, 1, rgb, strength * 0.3F, 0);
    }

    private static void disc(VertexConsumer out, Vector3f centre, Vector3f right, Vector3f up, float from, float to,
            int rgb, float inside, float outside) {
        for (int i = 0; i < HALO_PIECES; i++) {
            float a = Mth.TWO_PI * i / HALO_PIECES;
            float b = Mth.TWO_PI * (i + 1) / HALO_PIECES;
            vertex(out, spoke(centre, right, up, a, from), rgb, inside);
            vertex(out, spoke(centre, right, up, a, to), rgb, outside);
            vertex(out, spoke(centre, right, up, b, to), rgb, outside);
            vertex(out, spoke(centre, right, up, b, from), rgb, inside);
        }
    }

    private static Vector3f spoke(Vector3f centre, Vector3f right, Vector3f up, float angle, float length) {
        return new Vector3f(centre).fma(Mth.cos(angle) * length, right).fma(Mth.sin(angle) * length, up);
    }

    /**
     * The tail of something that flies: as wide as {@code width} at the centre of the pose, a point at
     * {@code end}. It turns around its axis to face the camera, and is brightest in its middle.
     */
    public static void tail(PoseStack poses, MultiBufferSource buffers, RenderType type, int rgb, Vec3 end, float width,
            float strength) {
        Matrix4f pose = poses.last().pose();
        VertexConsumer out = buffers.getBuffer(type);
        Vector3f[] axis = new Vector3f[TAIL_PIECES + 1];
        for (int i = 0; i <= TAIL_PIECES; i++) {
            axis[i] = pose.transformPosition(end.scale((double) i / TAIL_PIECES).toVector3f());
        }
        Vector3f along = new Vector3f(axis[TAIL_PIECES]).sub(axis[0]);
        for (int i = 0; i < TAIL_PIECES; i++) {
            float from = 1 - (float) i / TAIL_PIECES;
            float to = 1 - (float) (i + 1) / TAIL_PIECES;
            Vector3f wide = new Vector3f(along).cross(axis[i]);
            Vector3f thin = new Vector3f(along).cross(axis[i + 1]);
            if (wide.lengthSquared() < 1.0E-8F || thin.lengthSquared() < 1.0E-8F) {
                continue; // Seen from its very end.
            }
            wide.normalize(width * from);
            thin.normalize(width * to);
            for (int way = -1; way <= 1; way += 2) {
                vertex(out, axis[i], rgb, strength * from);
                vertex(out, new Vector3f(axis[i]).fma(way, wide), rgb, 0);
                vertex(out, new Vector3f(axis[i + 1]).fma(way, thin), rgb, 0);
                vertex(out, axis[i + 1], rgb, strength * to);
            }
        }
    }

    /** A thin ring in the pose's XY plane, soft at its edges. Seen from the side it is still a line. */
    public static void ring(PoseStack poses, MultiBufferSource buffers, int rgb, float radius, float width,
            float strength, Part part) {
        Matrix4f pose = poses.last().pose();
        float middle = pose.transformPosition(new Vector3f()).length();
        VertexConsumer out = buffers.getBuffer(GLOW);
        for (int i = 0; i < RING_PIECES; i++) {
            float a = Mth.TWO_PI * i / RING_PIECES;
            float b = Mth.TWO_PI * (i + 1) / RING_PIECES;
            if (part != Part.WHOLE) {
                float half = (a + b) / 2;
                boolean behind = pose.transformPosition(new Vector3f(Mth.cos(half) * radius, Mth.sin(half) * radius, 0))
                        .length() > middle;
                if (behind != (part == Part.BEHIND)) {
                    continue;
                }
            }
            band(out, pose, a, b, radius, radius - width, 0, rgb, strength);
            band(out, pose, a, b, radius, radius + width, 0, rgb, strength);
            band(out, pose, a, b, radius, radius, width / 2, rgb, strength);
            band(out, pose, a, b, radius, radius, -width / 2, rgb, strength);
        }
    }

    /** From the bright line of the ring to one of its faded edges. */
    private static void band(VertexConsumer out, Matrix4f pose, float a, float b, float radius, float edge, float depth,
            int rgb, float strength) {
        vertex(out, onRing(pose, a, radius, 0), rgb, strength);
        vertex(out, onRing(pose, a, edge, depth), rgb, 0);
        vertex(out, onRing(pose, b, edge, depth), rgb, 0);
        vertex(out, onRing(pose, b, radius, 0), rgb, strength);
    }

    private static Vector3f onRing(Matrix4f pose, float angle, float radius, float depth) {
        return pose.transformPosition(new Vector3f(Mth.cos(angle) * radius, Mth.sin(angle) * radius, depth));
    }

    /**
     * A crescent in the pose's XZ plane that flies towards +Z, brightest at its front edge and gone at its back. It has
     * a little height too, so that it is still a line when seen from its own plane.
     *
     * @param halfWidth from the middle to each horn
     * @param bulge     how far the middle goes ahead of the horns
     * @param thick     from the front edge to the back, in the middle
     */
    public static void crescent(PoseStack poses, MultiBufferSource buffers, RenderType type, int rgb, float halfWidth,
            float bulge, float thick, float height, float strength) {
        Matrix4f pose = poses.last().pose();
        VertexConsumer out = buffers.getBuffer(type);
        for (int i = 0; i < CRESCENT_PIECES; i++) {
            float a = 2F * i / CRESCENT_PIECES - 1;
            float b = 2F * (i + 1) / CRESCENT_PIECES - 1;
            float fromStrength = strength * (1 - a * a * a * a);
            float toStrength = strength * (1 - b * b * b * b);
            for (int way = -1; way <= 1; way++) {
                float back = way == 0 ? thick : thick * 0.25F;
                vertex(out, onCrescent(pose, a, halfWidth, bulge, 0, 0), rgb, fromStrength);
                vertex(out, onCrescent(pose, a, halfWidth, bulge, back, way * height), rgb, 0);
                vertex(out, onCrescent(pose, b, halfWidth, bulge, back, way * height), rgb, 0);
                vertex(out, onCrescent(pose, b, halfWidth, bulge, 0, 0), rgb, toStrength);
            }
        }
    }

    /** @param across from one horn, -1, to the other, 1 */
    private static Vector3f onCrescent(Matrix4f pose, float across, float halfWidth, float bulge, float back, float up) {
        float full = 1 - across * across;
        return pose.transformPosition(new Vector3f(across * halfWidth, up * full, bulge * (full - 0.5F) - back * full));
    }

    /**
     * A bolt of lightning between two points of the pose, with a white heart.
     *
     * @param jag  how far its bends stray, in blocks
     * @param seed the same seed gives the same bends: change it every couple of ticks
     */
    public static void lightning(PoseStack poses, MultiBufferSource buffers, int rgb, Vec3 from, Vec3 to, float width,
            float jag, float strength, long seed) {
        Matrix4f pose = poses.last().pose();
        RandomSource random = RandomSource.create(seed);
        Vec3[] points = new Vec3[ARC_PIECES + 1];
        points[0] = from;
        points[ARC_PIECES] = to;
        // Each half bends half as much as the whole: big turns with small ones on them, as real lightning has.
        float bend = jag;
        for (int step = ARC_PIECES; step > 1; step /= 2) {
            for (int i = step / 2; i < ARC_PIECES; i += step) {
                points[i] = points[i - step / 2].lerp(points[i + step / 2], 0.5).offsetRandom(random, bend);
            }
            bend *= 0.55F;
        }
        VertexConsumer out = buffers.getBuffer(GLOW);
        Vector3f before = pose.transformPosition(from.toVector3f());
        for (int i = 1; i <= ARC_PIECES; i++) {
            Vector3f next = pose.transformPosition(points[i].toVector3f());
            float thin = width * (1 - 0.8F * i / ARC_PIECES);
            streak(out, before, next, thin * 3.5F, rgb, strength * 0.45F);
            streak(out, before, next, thin, 0xFFFFFF, strength);
            before = next;
        }
    }

    /** A line of light between two points seen from the camera, faded towards both sides. */
    private static void streak(VertexConsumer out, Vector3f from, Vector3f to, float width, int rgb, float strength) {
        Vector3f side = new Vector3f(to).sub(from).cross(new Vector3f(from).normalize());
        if (side.lengthSquared() < 1.0E-10F) {
            return;
        }
        side.normalize(width);
        for (int way = -1; way <= 1; way += 2) {
            vertex(out, from, rgb, strength);
            vertex(out, new Vector3f(from).fma(way, side), rgb, 0);
            vertex(out, new Vector3f(to).fma(way, side), rgb, 0);
            vertex(out, to, rgb, strength);
        }
    }

    /**
     * The surface that a line leaves as it moves, brightest a little inside its outer edge and gone at both.
     *
     * @param inner    one end of the line at each moment, already where it is seen from the camera
     * @param outer    the other end
     * @param strength how strong it is at each moment
     */
    public static void ribbon(MultiBufferSource buffers, RenderType type, int rgb, Vector3f[] inner, Vector3f[] outer,
            float[] strength) {
        VertexConsumer out = buffers.getBuffer(type);
        for (int i = 0; i + 1 < inner.length; i++) {
            if (strength[i] <= 0 && strength[i + 1] <= 0) {
                continue;
            }
            Vector3f from = new Vector3f(inner[i]).lerp(outer[i], RIBBON_LINE);
            Vector3f to = new Vector3f(inner[i + 1]).lerp(outer[i + 1], RIBBON_LINE);
            vertex(out, from, rgb, strength[i]);
            vertex(out, inner[i], rgb, 0);
            vertex(out, inner[i + 1], rgb, 0);
            vertex(out, to, rgb, strength[i + 1]);
            vertex(out, from, rgb, strength[i]);
            vertex(out, outer[i], rgb, 0);
            vertex(out, outer[i + 1], rgb, 0);
            vertex(out, to, rgb, strength[i + 1]);
        }
    }

    /** A unit vector across the line of sight to {@code point}. */
    private static Vector3f across(Vector3f point) {
        Vector3f side = new Vector3f(point).cross(0, 1, 0);
        return side.lengthSquared() < 1.0E-8F ? new Vector3f(1, 0, 0) : side.normalize();
    }

    private static void vertex(VertexConsumer out, Vector3f at, int rgb, float strength) {
        out.addVertex(at.x, at.y, at.z)
                .setColor(FastColor.ARGB32.color(Math.round(Math.clamp(strength, 0F, 1F) * 255), rgb));
    }
}
