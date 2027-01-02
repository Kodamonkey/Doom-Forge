package dev.doomforge.grave.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.doomforge.DoomForge;
import dev.doomforge.config.MapConfig;
import dev.doomforge.grave.core.MapLayout;
import dev.doomforge.grave.core.MapMode;
import dev.doomforge.grave.core.MapPin;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;

/** The round map: north is up. Under a roof of rock the ground above says nothing, so only the marks stay. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MapHud {
    private static final ResourceLocation LAYER_ID = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "map");
    private static final ResourceLocation MARKS =
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/gui/map_marks.png");
    private static final int MARKS_SIZE = 128;
    private static final int CELL = 13;
    private static final int PLAYER_COLUMN = 5;

    private static final int PIECES = 64;
    private static final float[] COS = new float[PIECES + 1];
    private static final float[] SIN = new float[PIECES + 1];
    /** Share of the radius from which the ground darkens towards the frame. */
    private static final float CLEAR = 0.72F;
    private static final float DARKEST = 0.45F;

    private static final int NIGHT = 0x100F16;
    private static final int CAVE = 0x1C1A24;
    private static final int CAVE_LINE = 0x4A4458;
    private static final int OUTLINE = 0x0B0A0F;
    private static final int IRON_DARK = 0x2A2730;
    private static final int IRON_LIGHT = 0x77707F;
    private static final int EMBER = 0xF97316;

    /** Blocks above or below from which a mark says so. */
    private static final int ANOTHER_FLOOR = 6;
    /** Blocks of rock overhead that make a cave of a dark place. */
    private static final int ROCK = 4;
    private static final int LOOK_UP_EVERY = 5;
    private static final float FADE = 0.12F;
    private static final float SLIDE = 0.25F;

    private static final MapTerrain TERRAIN = new MapTerrain();
    private static List<MapMarks.Mark> marks = List.of();
    private static boolean underground;
    /** 0 in the open, 1 in a cave. */
    private static float cave;
    private static float caveBefore;
    private static float rows;
    private static float rowsBefore;

    static {
        for (int i = 0; i <= PIECES; i++) {
            COS[i] = Mth.cos(Mth.TWO_PI * i / PIECES);
            SIN[i] = Mth.sin(Mth.TWO_PI * i / PIECES);
        }
    }

    private MapHud() {
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EFFECTS, LAYER_ID, MapHud::render);
    }

    /** Null when the map is off. */
    @Nullable
    private static MapLayout layout(GuiGraphics graphics, float partial) {
        MapMode mode = MapConfig.mode();
        return mode == MapMode.OFF ? null : MapLayout.of(graphics.guiWidth(), graphics.guiHeight(), MapConfig.corner(),
                MapConfig.size() * mode.scale).lowered(Mth.lerp(partial, rowsBefore, rows), MapConfig.corner());
    }

    /** Half the width of the widest thing in the middle of the view, between those heights, that does not touch the map. */
    public static double besides(GuiGraphics graphics, float partial, int top, int bottom) {
        double half = graphics.guiWidth() / 2.0;
        MapLayout map = layout(graphics, partial);
        return map == null ? half : Math.min(half, map.besides(half, top, bottom));
    }

    /** The same for something on one side only: the map does not take anything from the other. */
    public static double beside(GuiGraphics graphics, float partial, int top, int bottom, boolean right) {
        MapLayout map = layout(graphics, partial);
        return map != null && map.x() > graphics.guiWidth() / 2.0 == right ? besides(graphics, partial, top, bottom) : graphics.guiWidth() / 2.0;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (MapKeys.MAP.consumeClick()) {
            MapConfig.setMode(MapConfig.mode().next());
        }
        LocalPlayer player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null || mc.isPaused()) {
            return;
        }
        MapMode mode = MapConfig.mode();
        rowsBefore = rows;
        rows = Mth.approach(rows, effectRows(player), SLIDE);
        if (player.tickCount % LOOK_UP_EVERY == 0) {
            underground = isUnderground(level, player);
        }
        caveBefore = cave;
        cave = Mth.approach(cave, underground ? 1 : 0, FADE);
        if (mode == MapMode.OFF) {
            return;
        }
        if (cave < 1) {
            TERRAIN.tick(level, player.chunkPosition().x, player.chunkPosition().z, Mth.positiveCeilDiv(mode.radius, 16));
        }
        marks = MapMarks.around(level.dimension(), player.position(), mode.radius);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        TERRAIN.forget();
        MapMarks.clear();
        marks = List.of();
        cave = caveBefore = rows = rowsBefore = 0;
    }

    /** The rows of icons Minecraft draws at the top right: good effects above, bad ones below. */
    private static int effectRows(LocalPlayer player) {
        int rows = 0;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.showIcon()) {
                rows = Math.max(rows, effect.getEffect().value().isBeneficial() ? 1 : 2);
            }
        }
        return rows;
    }

    private static boolean isUnderground(ClientLevel level, LocalPlayer player) {
        if (level.dimensionType().hasCeiling()) {
            return true;
        }
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        return level.dimensionType().hasSkyLight() && level.getBrightness(LightLayer.SKY, eyes) == 0
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING, eyes.getX(), eyes.getZ()) - eyes.getY() > ROCK;
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        MapLayout layout = layout(graphics, partial);
        if (layout == null) {
            return;
        }
        int reach = MapConfig.mode().radius;
        float radius = (float) layout.radius();
        Vec3 center = player.getPosition(partial);
        float rock = Mth.lerp(partial, caveBefore, cave);
        graphics.flush();
        PoseStack poses = graphics.pose();
        poses.pushPose();
        poses.translate(layout.x(), layout.y(), 0);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        ground(poses.last().pose(), radius, center, reach, 1 - rock);
        frame(poses.last().pose(), radius, rock);
        RenderSystem.enableCull();
        for (MapMarks.Mark mark : marks) {
            mark(graphics, mark, center, reach, radius);
        }
        poses.pushPose();
        poses.mulPose(Axis.ZP.rotationDegrees(player.getViewYRot(partial) + 180));
        poses.scale(0.8F, 0.8F, 1);
        sprite(graphics, PLAYER_COLUMN);
        poses.popPose();
        north(graphics, mc, radius);
        poses.popPose();
    }

    /** The picture wraps around, so its coordinates may go past its edge. */
    private static void ground(Matrix4f pose, float radius, Vec3 center, int reach, float shown) {
        disc(pose, radius, NIGHT);
        if (shown <= 0 || !TERRAIN.isReady()) {
            return;
        }
        float u = (float) (Mth.positiveModulo(center.x, MapTerrain.SIZE) / MapTerrain.SIZE);
        float v = (float) (Mth.positiveModulo(center.z, MapTerrain.SIZE) / MapTerrain.SIZE);
        float across = (float) reach / MapTerrain.SIZE;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, MapTerrain.TEXTURE);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP,
                DefaultVertexFormat.POSITION_TEX_COLOR);
        ring(out, pose, radius, u, v, across, 0, CLEAR, 1, 1, shown);
        ring(out, pose, radius, u, v, across, CLEAR, 1, 1, DARKEST, shown);
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static void ring(BufferBuilder out, Matrix4f pose, float radius, float u, float v, float across, float from,
            float to, float lightFrom, float lightTo, float alpha) {
        for (int i = 0; i <= PIECES; i++) {
            out.addVertex(pose, COS[i] * radius * from, SIN[i] * radius * from, 0)
                    .setUv(u + COS[i] * across * from, v + SIN[i] * across * from)
                    .setColor(lightFrom, lightFrom, lightFrom, alpha);
            out.addVertex(pose, COS[i] * radius * to, SIN[i] * radius * to, 0)
                    .setUv(u + COS[i] * across * to, v + SIN[i] * across * to)
                    .setColor(lightTo, lightTo, lightTo, alpha);
        }
    }

    private static void disc(Matrix4f pose, float radius, int rgb) {
        BufferBuilder out = lines();
        band(out, pose, 0, radius, rgb, rgb, 0.9F, 0);
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static BufferBuilder lines() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
    }

    /** @param relief how much brighter it is at the top left and darker at the bottom right */
    private static void band(BufferBuilder out, Matrix4f pose, float from, float to, int rgbFrom, int rgbTo, float alpha,
            float relief) {
        for (int i = 0; i <= PIECES; i++) {
            float light = 1 - relief * (COS[i] + SIN[i]) * 0.7F;
            tint(out.addVertex(pose, COS[i] * from, SIN[i] * from, 0), rgbFrom, light, alpha);
            tint(out.addVertex(pose, COS[i] * to, SIN[i] * to, 0), rgbTo, light, alpha);
        }
    }

    private static void tint(VertexConsumer vertex, int rgb, float light, float alpha) {
        vertex.setColor(Math.min(1, (rgb >> 16 & 0xFF) / 255F * light), Math.min(1, (rgb >> 8 & 0xFF) / 255F * light),
                Math.min(1, (rgb & 0xFF) / 255F * light), alpha);
    }

    private static void frame(Matrix4f pose, float radius, float rock) {
        BufferBuilder out = lines();
        if (rock > 0) {
            band(out, pose, 0, radius, CAVE, NIGHT, rock, 0);
            for (int i = 1; i <= 3; i++) {
                float at = radius * i / 4;
                band(out, pose, at - 0.25F, at + 0.25F, CAVE_LINE, CAVE_LINE, 0.55F * rock, 0);
            }
        }
        band(out, pose, radius - 0.5F, radius + 0.5F, OUTLINE, OUTLINE, 1, 0);
        band(out, pose, radius + 0.5F, radius + 1.5F, IRON_DARK, IRON_LIGHT, 1, -0.3F);
        band(out, pose, radius + 1.5F, radius + 3, IRON_LIGHT, IRON_DARK, 1, 0.45F);
        band(out, pose, radius + 3, radius + 4, OUTLINE, OUTLINE, 1, 0);
        BufferUploader.drawWithShader(out.buildOrThrow());
        // Three rivets with the ember showing; north has its letter.
        BufferBuilder studs = triangles();
        for (int i = 0; i < 3; i++) {
            float x = i == 0 ? radius + 2 : i == 1 ? 0 : -radius - 2;
            float y = i == 1 ? radius + 2 : 0;
            diamond(studs, pose, x, y, 3.2F, OUTLINE);
            diamond(studs, pose, x, y, 1.9F, EMBER);
        }
        BufferUploader.drawWithShader(studs.buildOrThrow());
    }

    private static BufferBuilder triangles() {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        return Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
    }

    private static void diamond(BufferBuilder out, Matrix4f pose, float x, float y, float size, int rgb) {
        triangle(out, pose, x - size, y, x, y - size, x + size, y, rgb);
        triangle(out, pose, x - size, y, x, y + size, x + size, y, rgb);
    }

    private static void triangle(BufferBuilder out, Matrix4f pose, float ax, float ay, float bx, float by, float cx,
            float cy, int rgb) {
        tint(out.addVertex(pose, ax, ay, 0), rgb, 1, 1);
        tint(out.addVertex(pose, bx, by, 0), rgb, 1, 1);
        tint(out.addVertex(pose, cx, cy, 0), rgb, 1, 1);
    }

    private static void north(GuiGraphics graphics, Minecraft mc, float radius) {
        PoseStack poses = graphics.pose();
        poses.pushPose();
        poses.translate(0, -radius - 2, 0);
        BufferBuilder plate = triangles();
        RenderSystem.disableCull();
        diamond(plate, poses.last().pose(), 0, 0, 6, OUTLINE);
        diamond(plate, poses.last().pose(), 0, 0, 5, IRON_DARK);
        BufferUploader.drawWithShader(plate.buildOrThrow());
        RenderSystem.enableCull();
        poses.scale(0.75F, 0.75F, 1);
        poses.translate(-mc.font.width("N") / 2F + 0.5F, -mc.font.lineHeight / 2F + 0.5F, 0);
        graphics.drawString(mc.font, "N", 0, 0, 0xFFFFD27A, false);
        poses.popPose();
        graphics.flush();
    }

    private static void mark(GuiGraphics graphics, MapMarks.Mark mark, Vec3 center, int reach, float radius) {
        MapPin pin = MapPin.of(mark.x() - center.x, mark.z() - center.z, reach, radius, 9);
        PoseStack poses = graphics.pose();
        poses.pushPose();
        poses.translate(pin.x(), pin.y(), 0);
        poses.scale(0.85F, 0.85F, 1);
        graphics.setColor(1, 1, 1, mark.kind().alpha);
        sprite(graphics, mark.kind().column);
        graphics.setColor(1, 1, 1, 1);
        double up = mark.y() - center.y;
        float turn = pin.outside() ? (float) pin.angle() : up > 0 ? -Mth.HALF_PI : Mth.HALF_PI;
        if (pin.outside() || Math.abs(up) > ANOTHER_FLOOR) {
            poses.mulPose(Axis.ZP.rotation(turn));
            RenderSystem.disableCull();
            BufferBuilder arrow = triangles();
            Matrix4f pose = poses.last().pose();
            float size = pin.outside() ? 1 : 0.8F;
            triangle(arrow, pose, 6, -4 * size, 6 + 5 * size, 0, 6, 4 * size, OUTLINE);
            triangle(arrow, pose, 6.8F, -2.4F * size, 6.8F + 2.8F * size, 0, 6.8F, 2.4F * size, mark.kind().rgb);
            BufferUploader.drawWithShader(arrow.buildOrThrow());
            RenderSystem.enableCull();
        }
        poses.popPose();
    }

    /** One of the drawings, around the origin. */
    private static void sprite(GuiGraphics graphics, int column) {
        graphics.pose().pushPose();
        graphics.pose().translate(-CELL / 2F, -CELL / 2F, 0);
        RenderSystem.enableBlend();
        graphics.blit(MARKS, 0, 0, column * CELL, 0F, CELL, CELL, MARKS_SIZE, MARKS_SIZE);
        graphics.pose().popPose();
    }
}
