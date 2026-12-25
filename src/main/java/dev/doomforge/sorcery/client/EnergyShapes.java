package dev.doomforge.sorcery.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Light made of plain geometry: soft glows, spheres, rings and lightning. Everything is drawn about the
 * origin of the given pose, at full brightness, in ARGB colours whose alpha is the strength.
 *
 * <p>In the hand and in the world alike, Minecraft gives poses whose origin is the camera, and that is all
 * these shapes need to know to turn towards the viewer.
 */
public final class EnergyShapes {
    /** Adds light to what is behind. */
    private static final RenderType LIGHT = type("doomforge_light", RenderStateShard.LIGHTNING_TRANSPARENCY,
            RenderStateShard.COLOR_WRITE);
    /** Covers what is behind, so that a sphere keeps its colour against a bright sky and hides half its ring. */
    private static final RenderType MATTER = type("doomforge_matter", RenderStateShard.TRANSLUCENT_TRANSPARENCY,
            RenderStateShard.COLOR_DEPTH_WRITE);

    private static final int WHITE = 0xFFFFFF;
    private static final int GLOW_SIDES = 20;
    /** A glow is brightest at the centre: radius and strength of its rings, out to nothing. */
    private static final float[] GLOW_RADII = {0.0F, 0.22F, 0.5F, 1.0F};
    private static final float[] GLOW_STRENGTHS = {1.0F, 0.62F, 0.2F, 0.0F};
    private static final int RING_SIDES = 48;
    private static final int ARC_STEPS = 7;
    /** Blocks by which a glow stands in front of its centre, or its flat disc would cut through a finger. */
    private static final float IN_FRONT = 0.04F;

    private static final List<Vector3f> BALL_POINTS = new ArrayList<>();
    private static final List<int[]> BALL_FACES = ball(2);

    private EnergyShapes() {
    }

    private static RenderType type(String name, RenderStateShard.TransparencyStateShard blend,
            RenderStateShard.WriteMaskStateShard writes) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 1536,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                        .setTransparencyState(blend)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setWriteMaskState(writes)
                        .createCompositeState(false));
    }

    /** A round light with no edge, always facing the viewer. */
    public static void glow(PoseStack poses, MultiBufferSource buffers, int color, float radius) {
        glow(poses, buffers, color, radius, IN_FRONT);
    }

    private static void glow(PoseStack poses, MultiBufferSource buffers, int color, float radius, float inFront) {
        Matrix4f pose = poses.last().pose();
        Vector3f center = pose.transformPosition(new Vector3f());
        float size = radius * scale(pose);
        Vector3f toViewer = new Vector3f(center).negate().normalize();
        center.fma(Math.min(inFront, center.length() * 0.5F), toViewer);
        Vector3f right = perpendicular(toViewer);
        Vector3f up = new Vector3f(toViewer).cross(right);
        VertexConsumer out = buffers.getBuffer(LIGHT);
        for (int side = 0; side < GLOW_SIDES; side++) {
            for (int ring = 1; ring < GLOW_RADII.length; ring++) {
                int inner = fade(color, GLOW_STRENGTHS[ring - 1]);
                int outer = fade(color, GLOW_STRENGTHS[ring]);
                Vector3f a = around(center, right, up, side, GLOW_SIDES, size * GLOW_RADII[ring - 1]);
                Vector3f b = around(center, right, up, side + 1, GLOW_SIDES, size * GLOW_RADII[ring - 1]);
                Vector3f c = around(center, right, up, side + 1, GLOW_SIDES, size * GLOW_RADII[ring]);
                Vector3f d = around(center, right, up, side, GLOW_SIDES, size * GLOW_RADII[ring]);
                quad(out, a, inner, b, inner, c, outer, d, outer);
            }
        }
    }

    /**
     * A ball of energy: a deep body that swirls, a bright rim, a white heart and a halo.
     *
     * @param body colour of its inside, and {@code rim} that of its edge and its halo
     * @param time ticks, for the swirl
     */
    public static void sphere(PoseStack poses, MultiBufferSource buffers, int body, int rim, float radius,
            float time) {
        glow(poses, buffers, fade(rim, 0.55F), radius * 2.6F);
        Matrix4f pose = poses.last().pose();
        Vector3f center = pose.transformPosition(new Vector3f());
        Vector3f toViewer = new Vector3f(center).negate().normalize();
        int count = BALL_POINTS.size();
        Vector3f[] at = new Vector3f[count];
        float[] facing = new float[count];
        int[] matter = new int[count];
        int[] light = new int[count];
        for (int i = 0; i < count; i++) {
            Vector3f n = BALL_POINTS.get(i);
            float swirl = Mth.sin(n.x * 4.1F + n.y * 2.3F + time * 0.45F) * Mth.sin(n.z * 3.7F - n.y * 3.1F - time * 0.31F);
            at[i] = pose.transformPosition(new Vector3f(n).mul(radius * (1 + 0.05F * swirl)));
            facing[i] = new Vector3f(at[i]).sub(center).normalize().dot(toViewer);
            float edge = 1 - Mth.clamp(facing[i], 0.0F, 1.0F);
            matter[i] = fade(FastColor.ARGB32.lerp(edge * edge, body, rim), 0.92F - 0.35F * edge);
            light[i] = fade(rim, Mth.clamp(edge * edge * 0.9F + Math.max(0, swirl) * 0.7F, 0.0F, 1.0F));
        }
        surface(buffers.getBuffer(MATTER), at, facing, matter);
        surface(buffers.getBuffer(LIGHT), at, facing, light);
        glow(poses, buffers, fade(FastColor.ARGB32.lerp(0.8F, rim, color(rim, WHITE)), 0.9F), radius * 0.8F,
                radius * scale(pose) * 1.1F);
    }

    /** The half of a ball that faces the viewer. */
    private static void surface(VertexConsumer out, Vector3f[] at, float[] facing, int[] colors) {
        for (int[] face : BALL_FACES) {
            if (facing[face[0]] + facing[face[1]] + facing[face[2]] <= 0) {
                continue;
            }
            for (int i : face) {
                put(out, at[i], colors[i]);
            }
        }
    }

    /** A thin circle in the pose's x and y, white hot in the middle of its line. */
    public static void ring(PoseStack poses, MultiBufferSource buffers, int color, float radius, float width) {
        Matrix4f pose = poses.last().pose();
        Vector3f center = new Vector3f();
        Vector3f x = new Vector3f(1, 0, 0);
        Vector3f y = new Vector3f(0, 1, 0);
        VertexConsumer out = buffers.getBuffer(LIGHT);
        band(out, pose, center, x, y, radius, width, color);
        band(out, pose, center, x, y, radius, width * 0.3F, color(color, WHITE));
    }

    private static void band(VertexConsumer out, Matrix4f pose, Vector3f center, Vector3f x, Vector3f y,
            float radius, float width, int color) {
        int none = fade(color, 0);
        for (int side = 0; side < RING_SIDES; side++) {
            Vector3f[] edge = new Vector3f[6];
            for (int i = 0; i < 3; i++) {
                float r = Math.max(0, radius + (i - 1) * width);
                edge[i] = pose.transformPosition(around(center, x, y, side, RING_SIDES, r));
                edge[i + 3] = pose.transformPosition(around(center, x, y, side + 1, RING_SIDES, r));
            }
            quad(out, edge[0], none, edge[3], none, edge[4], color, edge[1], color);
            quad(out, edge[1], color, edge[4], color, edge[5], none, edge[2], none);
        }
    }

    /**
     * A bolt of lightning between two points of the pose. The same seed always draws the same one: change it
     * every tick or two to make it crackle.
     */
    public static void arc(PoseStack poses, MultiBufferSource buffers, int color, Vector3f from, Vector3f to,
            float width, long seed) {
        Matrix4f pose = poses.last().pose();
        RandomSource random = RandomSource.create(seed);
        float jag = from.distance(to) * 0.1F;
        Vector3f[] at = new Vector3f[ARC_STEPS + 1];
        for (int i = 0; i <= ARC_STEPS; i++) {
            Vector3f p = new Vector3f(from).lerp(to, (float) i / ARC_STEPS);
            if (i > 0 && i < ARC_STEPS) {
                p.add(jag * (random.nextFloat() * 2 - 1), jag * (random.nextFloat() * 2 - 1),
                        jag * (random.nextFloat() * 2 - 1));
            }
            at[i] = pose.transformPosition(p);
        }
        VertexConsumer out = buffers.getBuffer(LIGHT);
        float size = width * scale(pose);
        ribbon(out, at, size * 3.5F, fade(color, 0.7F));
        ribbon(out, at, size * 0.5F, color(color, WHITE));
    }

    /** A line that faces the viewer and fades towards its sides. */
    private static void ribbon(VertexConsumer out, Vector3f[] at, float width, int color) {
        int none = fade(color, 0);
        Vector3f[] sides = new Vector3f[at.length];
        for (int i = 0; i < at.length; i++) {
            Vector3f along = new Vector3f(at[Math.min(i + 1, at.length - 1)]).sub(at[Math.max(i - 1, 0)]);
            Vector3f side = along.cross(at[i]);
            sides[i] = side.lengthSquared() < 1.0E-12F ? new Vector3f() : side.normalize(width);
        }
        for (int i = 0; i + 1 < at.length; i++) {
            Vector3f a = at[i];
            Vector3f b = at[i + 1];
            quad(out, new Vector3f(a).add(sides[i]), none, new Vector3f(b).add(sides[i + 1]), none, b, color, a, color);
            quad(out, a, color, b, color, new Vector3f(b).sub(sides[i + 1]), none, new Vector3f(a).sub(sides[i]), none);
        }
    }

    /** The colour with its strength multiplied. */
    public static int fade(int color, float by) {
        return FastColor.ARGB32.color(Mth.clamp((int) (FastColor.ARGB32.alpha(color) * by), 0, 255), color);
    }

    private static int color(int strength, int rgb) {
        return FastColor.ARGB32.color(FastColor.ARGB32.alpha(strength), rgb);
    }

    private static float scale(Matrix4f pose) {
        return pose.transformDirection(new Vector3f(1, 0, 0)).length();
    }

    private static Vector3f perpendicular(Vector3f v) {
        Vector3f other = Math.abs(v.y) < 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0);
        return other.cross(v).normalize();
    }

    private static Vector3f around(Vector3f center, Vector3f x, Vector3f y, int step, int steps, float radius) {
        float angle = Mth.TWO_PI * step / steps;
        return new Vector3f(center).fma(radius * Mth.cos(angle), x).fma(radius * Mth.sin(angle), y);
    }

    private static void quad(VertexConsumer out, Vector3f a, int ca, Vector3f b, int cb, Vector3f c, int cc,
            Vector3f d, int cd) {
        put(out, a, ca);
        put(out, b, cb);
        put(out, c, cc);
        put(out, a, ca);
        put(out, c, cc);
        put(out, d, cd);
    }

    private static void put(VertexConsumer out, Vector3f at, int color) {
        out.addVertex(at.x, at.y, at.z).setColor(color);
    }

    /** An icosahedron with every face split in four, {@code splits} times. Fills {@link #BALL_POINTS}. */
    private static List<int[]> ball(int splits) {
        float g = (1 + Mth.sqrt(5)) / 2;
        float[][] corners = {{-1, g, 0}, {1, g, 0}, {-1, -g, 0}, {1, -g, 0}, {0, -1, g}, {0, 1, g}, {0, -1, -g},
            {0, 1, -g}, {g, 0, -1}, {g, 0, 1}, {-g, 0, -1}, {-g, 0, 1}};
        for (float[] c : corners) {
            BALL_POINTS.add(new Vector3f(c[0], c[1], c[2]).normalize());
        }
        List<int[]> faces = List.of(new int[] {0, 11, 5}, new int[] {0, 5, 1}, new int[] {0, 1, 7},
                new int[] {0, 7, 10}, new int[] {0, 10, 11}, new int[] {1, 5, 9}, new int[] {5, 11, 4},
                new int[] {11, 10, 2}, new int[] {10, 7, 6}, new int[] {7, 1, 8}, new int[] {3, 9, 4},
                new int[] {3, 4, 2}, new int[] {3, 2, 6}, new int[] {3, 6, 8}, new int[] {3, 8, 9},
                new int[] {4, 9, 5}, new int[] {2, 4, 11}, new int[] {6, 2, 10}, new int[] {8, 6, 7},
                new int[] {9, 8, 1});
        for (int i = 0; i < splits; i++) {
            Map<Long, Integer> middles = new HashMap<>();
            List<int[]> smaller = new ArrayList<>();
            for (int[] f : faces) {
                int a = middle(middles, f[0], f[1]);
                int b = middle(middles, f[1], f[2]);
                int c = middle(middles, f[2], f[0]);
                smaller.add(new int[] {f[0], a, c});
                smaller.add(new int[] {f[1], b, a});
                smaller.add(new int[] {f[2], c, b});
                smaller.add(new int[] {a, b, c});
            }
            faces = smaller;
        }
        return faces;
    }

    private static int middle(Map<Long, Integer> known, int a, int b) {
        return known.computeIfAbsent((long) Math.min(a, b) << 32 | Math.max(a, b), key -> {
            BALL_POINTS.add(new Vector3f(BALL_POINTS.get(a)).add(BALL_POINTS.get(b)).normalize());
            return BALL_POINTS.size() - 1;
        });
    }
}
