package dev.doomforge.mobility.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.doomforge.DoomForge;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The crosshair of the {@link ShoulderCamera}. Blows, blocks and projectiles start at the player's eyes and not at
 * the camera, so the middle of the screen is not where they land: this looks along the player's own aim for the
 * first thing in the way and draws the crosshair on it. It moves towards the middle the further that is.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class AimReticle {
    private static final ResourceLocation LAYER_ID = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "aim");
    private static final ResourceLocation CROSSHAIR = ResourceLocation.withDefaultNamespace("hud/crosshair");
    private static final int SIZE = 15;
    private static final double RANGE = 48;

    private static double distance = RANGE;
    private static double distanceBefore = RANGE;
    private static boolean shown;
    /** From the middle of the screen, in halves of it: 1 is the right or the upper edge. */
    private static float x;
    private static float y;

    private AimReticle() {
    }

    /** Where the crosshair is, from the middle of the screen in halves of it, or null if it is not there. */
    public static float[] position() {
        return shown ? new float[] {x, y} : null;
    }

    /** Where the player's aim ends. */
    public static Vec3 target(LocalPlayer player, float partialTick) {
        return player.getEyePosition(partialTick).add(player.getViewVector(partialTick)
                .scale(Mth.lerp(partialTick, distanceBefore, distance)));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ShoulderCamera.active()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        Vec3 eyes = player.getEyePosition();
        Vec3 way = player.getViewVector(1).scale(RANGE);
        HitResult block = player.level().clip(new ClipContext(eyes, eyes.add(way), ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
        Vec3 end = block.getLocation();
        AABB path = player.getBoundingBox().expandTowards(end.subtract(eyes)).inflate(1);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eyes, end, path,
                e -> !e.isSpectator() && e.isPickable(), end.distanceToSqr(eyes));
        distanceBefore = distance;
        distance = (entity == null ? end : entity.getLocation()).distanceTo(eyes);
    }

    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        shown = false;
        if (!ShoulderCamera.active()) {
            return;
        }
        Camera camera = event.getCamera();
        Vector3f at = target(Minecraft.getInstance().player, camera.getPartialTickTime())
                .subtract(camera.getPosition()).toVector3f()
                .rotate(camera.rotation().conjugate(new Quaternionf()));
        if (at.z >= -0.05F) {
            return;
        }
        // Only how much the projection widens. It also carries the sway of walking, which would shake the crosshair.
        Matrix4f projection = event.getProjectionMatrix();
        x = at.x / -at.z * Vector3f.length(projection.m00(), projection.m10(), projection.m20());
        y = at.y / -at.z * Vector3f.length(projection.m01(), projection.m11(), projection.m21());
        shown = true;
    }

    @SubscribeEvent
    public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, LAYER_ID, AimReticle::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!shown || mc.player == null || mc.player.isSpectator() || !ShoulderCamera.active()) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate((graphics.guiWidth() * (1 + x) - SIZE) / 2, (graphics.guiHeight() * (1 - y) - SIZE) / 2, 0);
        RenderSystem.enableBlend();
        // Minecraft's own: it inverts what is behind.
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        graphics.blitSprite(CROSSHAIR, 0, 0, SIZE, SIZE);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }
}
