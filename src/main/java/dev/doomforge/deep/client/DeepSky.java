package dev.doomforge.deep.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.deep.Hall;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** There is no sky: the air of a furnace, the colour of old embers, and of gold once the forge burns again. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class DeepSky extends DimensionSpecialEffects {
    private static final Vec3 AIR = new Vec3(0.17, 0.062, 0.042);
    private static final Vec3 GOLDEN = new Vec3(0.62, 0.36, 0.13);
    private static final float CLEAR = 14;
    private static final float BLIND = 92;

    DeepSky() {
        super(Float.NaN, true, SkyType.NONE, false, true);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
        return colour;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera, Matrix4f projection,
            boolean foggy, Runnable setupFog) {
        return true;
    }

    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poses, double x, double y, double z,
            Matrix4f modelView, Matrix4f projection) {
        return true;
    }

    /** What nothing lights is not grey but the dark red of the lake below. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTick, float skyDarken, float flicker, float skyLight, int block,
            int sky, Vector3f colours) {
        float gold = DeepMoments.gold(partialTick);
        float floor = LightTexture.getBrightness(level.dimensionType(), block);
        colours.set(Math.min(1, colours.x * 0.6F + 0.5F + 0.2F * floor), Math.min(1, colours.y * 0.6F + 0.38F + 0.08F * gold),
                Math.min(1, colours.z * 0.6F + 0.34F));
    }

    @SubscribeEvent
    public static void onColour(ViewportEvent.ComputeFogColor event) {
        if (!here(event.getCamera())) {
            return;
        }
        Vec3 colour = AIR.lerp(GOLDEN, DeepMoments.gold((float) event.getPartialTick()));
        event.setRed((float) colour.x);
        event.setGreen((float) colour.y);
        event.setBlue((float) colour.z);
    }

    @SubscribeEvent
    public static void onDistance(ViewportEvent.RenderFog event) {
        if (!here(event.getCamera()) || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE) {
            return;
        }
        event.setNearPlaneDistance(CLEAR);
        event.setFarPlaneDistance(BLIND);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    private static boolean here(Camera camera) {
        return Minecraft.getInstance().level != null && Hall.is(Minecraft.getInstance().level)
                && camera.getFluidInCamera() == FogType.NONE;
    }
}
