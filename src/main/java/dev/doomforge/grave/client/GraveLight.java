package dev.doomforge.grave.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.grave.Grave;
import dev.doomforge.grave.Graves;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The player's own tombstones in the world: the stone, its embers and the light that shows from far away. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class GraveLight {
    private static final ModelResourceLocation STONE = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "block/tombstone"));
    private static final String MARKS = "tombstone";

    /** Without fog, unlike the light of the spells: it has to be found from the other side of the murk. */
    private static final RenderType BEAM = beam("doomforge_grave_beam", RenderStateShard.TRANSLUCENT_TRANSPARENCY);
    private static final RenderType BEAM_CORE = beam("doomforge_grave_beam_core", RenderStateShard.LIGHTNING_TRANSPARENCY);
    private static final int GREEN = 0x26D368;
    private static final int PALE = 0x7DFFAE;
    private static final int HEIGHT = 220;
    private static final int PIECES = 22;
    private static final float WIDTH = 0.55F;
    /** Least width as a share of the distance, so that it never gets thinner than a few pixels. */
    private static final float THINNEST = 0.024F;
    /** Closer than this the light fades, or it would fill the eyes of whoever comes for it. */
    private static final double CLEAR = 6;
    /** Blocks the foot of a very distant one goes down. */
    private static final double SUNK = 12;
    private static final float SCALE = 1.2F;
    private static final double STONE_RANGE = 96;
    private static final double SPARK_RANGE = 24;
    /** Two tombstones this close are drawn as one. */
    private static final double SAME = 0.6;
    /** The night does not hide it. */
    private static final int LEAST_LIGHT = 6;

    private static Graves known;

    private GraveLight() {
    }

    private static RenderType beam(String name, RenderStateShard.TransparencyStateShard transparency) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                        .setTransparencyState(transparency)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .createCompositeState(false));
    }

    @SubscribeEvent
    public static void registerModel(ModelEvent.RegisterAdditional event) {
        event.register(STONE);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            known = null;
            return;
        }
        Graves graves = Graves.of(mc.player);
        if (graves != known) { // Each sync brings a new object.
            known = graves;
            MapMarks.set(MARKS, graves.all().stream().map(g -> new MapMarks.Mark(MapMarks.Kind.TOMBSTONE,
                    g.spot().dimension(), g.spot().at())).toList());
        }
        if (mc.isPaused()) {
            return;
        }
        for (Grave grave : graves.all()) {
            Vec3 at = grave.spot().at();
            if (isHere(mc.level, grave) && at.closerThan(mc.player.position(), SPARK_RANGE)) {
                sparks(mc.level, at);
            }
        }
    }

    private static boolean isHere(ClientLevel level, Grave grave) {
        return grave.spot().dimension() == level.dimension();
    }

    private static void sparks(ClientLevel level, Vec3 at) {
        RandomSource random = level.random;
        if (random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, at.x + random.nextGaussian() * 0.25,
                    at.y + 0.3 + random.nextDouble() * 0.8, at.z + random.nextGaussian() * 0.25, 0, 0.015, 0);
        }
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        boolean stones = event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        Minecraft mc = Minecraft.getInstance();
        if (!stones && event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || known == null
                || mc.level == null) {
            return;
        }
        List<Grave> graves = known.all();
        if (graves.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        float time = AnimClock.ticks() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (int i = 0; i < graves.size(); i++) {
            Grave grave = graves.get(i);
            if (!isHere(mc.level, grave) || isDrawnAlready(graves, i)) {
                continue;
            }
            Vec3 way = grave.spot().at().subtract(camera);
            if (!stones) {
                beam(event.getPoseStack(), buffers, way, mc.gameRenderer.getRenderDistance(), time);
            } else if (way.lengthSqr() < STONE_RANGE * STONE_RANGE) {
                stone(event.getPoseStack(), buffers, mc, grave, way, time);
            }
        }
        buffers.endBatch();
    }

    private static boolean isDrawnAlready(List<Grave> graves, int index) {
        Grave grave = graves.get(index);
        for (int i = 0; i < index; i++) {
            if (graves.get(i).spot().dimension() == grave.spot().dimension()
                    && graves.get(i).spot().at().closerThan(grave.spot().at(), SAME)) {
                return true;
            }
        }
        return false;
    }

    private static void stone(PoseStack poses, MultiBufferSource buffers, Minecraft mc, Grave grave, Vec3 way,
            float time) {
        BakedModel model = mc.getModelManager().getModel(STONE);
        Vec3 at = grave.spot().at();
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.x, at.y + 0.5, at.z));
        light = LightTexture.pack(Math.max(LEAST_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
        poses.pushPose();
        poses.translate(way.x, way.y, way.z);
        if (grave.spot().floating()) {
            poses.translate(0, 0.08 * Mth.sin(time * 0.06F), 0);
        }
        poses.mulPose(Axis.YP.rotationDegrees(-grave.yaw()));
        // It has sunk a little on one side, as old stones do.
        poses.mulPose(Axis.ZP.rotationDegrees(-4));
        poses.scale(SCALE, SCALE, SCALE);
        poses.translate(-0.5, -0.05, -0.5);
        mc.getBlockRenderer().getModelRenderer().renderModel(poses.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, model, 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
        poses.popPose();
    }

    /** A flat ribbon that always faces the camera. Beyond what is drawn of the world, it stands at the edge of it. */
    private static void beam(PoseStack poses, MultiBufferSource buffers, Vec3 way, float worldEnd, float time) {
        double far = way.horizontalDistance();
        double limit = worldEnd * 0.8;
        double scale = far > limit ? limit / far : 1;
        double x = way.x * scale;
        double z = way.z * scale;
        double y = way.y * scale;
        far *= scale;
        float near = (float) Mth.clamp((far - 0.8) / CLEAR, 0.12, 1);
        float half = Math.max(WIDTH / 2, (float) far * THINNEST / 2);
        // Sideways as the camera sees it.
        float sideX = far < 0.01 ? 1 : (float) (-z / far);
        float sideZ = far < 0.01 ? 0 : (float) (x / far);
        poses.pushPose();
        // Brought closer it would start over the line of the ground: lower down, the land hides its foot.
        poses.translate(x, y + 1.1 * scale - SUNK * (1 - scale), z);
        PoseStack.Pose pose = poses.last();
        VertexConsumer soft = buffers.getBuffer(BEAM);
        ribbon(soft, pose, sideX * half * 2.2F, sideZ * half * 2.2F, GREEN, 0.34F * near, time);
        ribbon(soft, pose, sideX * half, sideZ * half, GREEN, 0.7F * near, time);
        ribbon(buffers.getBuffer(BEAM_CORE), pose, sideX * half * 0.55F, sideZ * half * 0.55F, PALE, 0.4F * near, time);
        poses.popPose();
    }

    /** Strongest along its middle and gone at both sides; it wavers as it rises and thins out into the sky. */
    private static void ribbon(VertexConsumer out, PoseStack.Pose pose, float sideX, float sideZ, int rgb, float strength,
            float time) {
        for (int i = 0; i < PIECES; i++) {
            float low = heightOf(i);
            float high = heightOf(i + 1);
            int bottom = (int) (255 * strength * strengthAt(i, low, time)) << 24 | rgb;
            int top = (int) (255 * strength * strengthAt(i + 1, high, time)) << 24 | rgb;
            for (int side = -1; side <= 1; side += 2) {
                out.addVertex(pose, 0, low, 0).setColor(bottom);
                out.addVertex(pose, sideX * side, low, sideZ * side).setColor(rgb);
                out.addVertex(pose, sideX * side, high, sideZ * side).setColor(rgb);
                out.addVertex(pose, 0, high, 0).setColor(top);
            }
        }
    }

    /** Short pieces near the ground, where they are seen from close. */
    private static float heightOf(int piece) {
        float share = (float) piece / PIECES;
        return HEIGHT * share * share;
    }

    private static float strengthAt(int piece, float height, float time) {
        if (piece == 0) {
            return 0.25F;
        }
        return (1 - height / HEIGHT) * (0.88F + 0.12F * Mth.sin(height * 0.35F - time * 0.12F));
    }
}
