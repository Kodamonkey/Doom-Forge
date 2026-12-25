package dev.doomforge.deep.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.doomforge.DoomForge;
import dev.doomforge.deep.DeepRegistry;
import dev.doomforge.deep.Hall;
import dev.doomforge.deep.core.HallPlan;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * What burns in the great mouth: three sheets of flame, one behind the other, before the blocks of its far wall. Each is
 * one picture as wide as the mouth, so nothing of it repeats. Drawn before the creatures, so that they stand in front.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class GreatFire {
    /** Pictures of each sheet, in columns and rows, and ticks that each one stays. */
    private static final int COLUMNS = 6;
    private static final int ROWS = 4;
    private static final int TICKS = 2;
    private static final float HALF_WIDTH = 12;

    /** @param north from the middle of the hall; {@code foot} and {@code high} in blocks, from the floor */
    private record Sheet(RenderType type, double north, float foot, float high, int shift) {}

    private static final List<Sheet> SHEETS = List.of(
            new Sheet(type("back"), HallPlan.FIRE - 0.7, -5, 26, 0),
            new Sheet(type("middle"), HallPlan.FIRE - 1.8, -5, 22, 7),
            new Sheet(type("front"), HallPlan.FIRE - 3.3, -4, 14, 15));
    /** Of the glow around it. */
    private static final double GLOW_NORTH = HallPlan.FIRE - 6;
    private static final int EMBER = 0xFF5A14;

    /** By heat, asleep, lit, about to burst and roaring: how high the flames go and what is left of their colour. */
    private static final float[] HEIGHT = {0.8F, 1, 1, 1.14F};
    private static final int[] COLOUR = {0xE09C8C, 0xFFF0E4, 0xFFF0E4, 0xFFFFFF};
    private static final float[] GLOW = {0.16F, 0.26F, 0.26F, 0.4F};

    private static float height;
    private static float glow;
    private static int colour = -1;

    private GreatFire() {
    }

    private static RenderType type(String name) {
        ResourceLocation picture = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "textures/environment/great_fire_" + name + ".png");
        return RenderType.create("doomforge_great_fire_" + name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 256,
                false, false, RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new RenderStateShard.TextureStateShard(picture, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .createCompositeState(false));
    }

    /** It grows and dies down little by little. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        int heat = mc.level != null && Hall.is(mc.level) ? Hall.mouth(mc.level) : -1;
        if (heat < 0) {
            height = 0;
            return;
        }
        boolean first = height == 0;
        height = first ? HEIGHT[heat] : Mth.lerp(0.08F, height, HEIGHT[heat]);
        glow = first ? GLOW[heat] : Mth.lerp(0.08F, glow, GLOW[heat]);
        colour = first ? COLOUR[heat] : FastColor.ARGB32.lerp(0.08F, 0xFF000000 | colour, 0xFF000000 | COLOUR[heat]);
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || height == 0 || mc.level == null || !Hall.is(mc.level)) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        PoseStack poses = new PoseStack();
        poses.mulPose(event.getModelViewMatrix());
        poses.translate(Hall.MIDDLE.x - eye.x, Hall.MIDDLE.y - eye.y, Hall.MIDDLE.z - eye.z);
        int step = (int) (mc.level.getGameTime() / TICKS);
        for (Sheet sheet : SHEETS) {
            draw(sheet, step + sheet.shift, poses.last());
        }
        glow(poses.last(), mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false));
    }

    private static void draw(Sheet sheet, int step, PoseStack.Pose pose) {
        int frame = Math.floorMod(step, COLUMNS * ROWS);
        float u = frame % COLUMNS / (float) COLUMNS;
        float v = frame / COLUMNS / (float) ROWS;
        float z = (float) -sheet.north;
        float top = sheet.foot + sheet.high * height;
        int c = 0xFF000000 | colour;
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        out.addVertex(pose, -HALF_WIDTH, sheet.foot, z).setUv(u, v + 1F / ROWS).setColor(c);
        out.addVertex(pose, HALF_WIDTH, sheet.foot, z).setUv(u + 1F / COLUMNS, v + 1F / ROWS).setColor(c);
        out.addVertex(pose, HALF_WIDTH, top, z).setUv(u + 1F / COLUMNS, v).setColor(c);
        out.addVertex(pose, -HALF_WIDTH, top, z).setUv(u, v).setColor(c);
        sheet.type.draw(out.buildOrThrow());
    }

    /** The air before it is lit too, and that gives light to the teeth and the lips. */
    private static void glow(PoseStack.Pose pose, float t) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float breath = 0.92F + 0.05F * Mth.sin(t * 0.13F) + 0.03F * Mth.sin(t * 0.37F);
        int heart = FloorLight.argb(EMBER, glow * breath);
        int edge = FloorLight.argb(EMBER, 0);
        float z = (float) -GLOW_NORTH;
        int sides = 24;
        for (int i = 0; i < sides; i++) {
            float a = Mth.TWO_PI * i / sides;
            float b = Mth.TWO_PI * (i + 1) / sides;
            out.addVertex(pose, 0, 3, z).setColor(heart);
            out.addVertex(pose, 0, 3, z).setColor(heart);
            out.addVertex(pose, Mth.cos(b) * 23, 3 + Mth.sin(b) * 25, z).setColor(edge);
            out.addVertex(pose, Mth.cos(a) * 23, 3 + Mth.sin(a) * 25, z).setColor(edge);
        }
        FloorLight.BRIGHT.draw(out.buildOrThrow());
    }

    /** The far wall is only embers: hottest low in the middle, nearly out under the arch. The two vents over it burn as they are. */
    @SubscribeEvent
    public static void colours(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, index) -> pos == null ? -1 : wall(pos), DeepRegistry.FIRE.get());
    }

    private static int wall(BlockPos pos) {
        int up = pos.getY() - Hall.FLOOR;
        if (up > 21) {
            return -1;
        }
        double far = Math.hypot(pos.getX() / 14.0, (up + 4) / 26.0);
        return FastColor.ARGB32.lerp((float) Mth.clamp(1 - far, 0, 1), 0xFF381210, 0xFFB45444);
    }
}
