package dev.doomforge.place.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.doomforge.DoomForge;
import dev.doomforge.place.Places;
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

/**
 * The air and the light of the held days. The dimension has a sky that gives light, at midnight, so that a place can
 * tell what is under a roof; what colour it is, or whether it is seen at all, each place says here. So far there is only
 * the Small Anvil: the inside of a fire.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class PlaceSky extends DimensionSpecialEffects {
    private static final Vec3 FIRE = new Vec3(0.36, 0.14, 0.05);
    private static final float CLEAR = 15;
    /** Less than from one room to the next. */
    private static final float BLIND = 60;

    PlaceSky() {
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

    /** From the embers alone, over a warm half light: neither the night nor the rain of the world outside gets in. */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTick, float skyDarken, float flicker, float skyLight, int block,
            int sky, Vector3f colours) {
        float ember = LightTexture.getBrightness(level.dimensionType(), block);
        colours.set(Math.min(1, 0.6F + 0.4F * ember), Math.min(1, 0.46F + 0.34F * ember), Math.min(1, 0.4F + 0.2F * ember));
    }

    @SubscribeEvent
    public static void onColour(ViewportEvent.ComputeFogColor event) {
        if (here(event.getCamera())) {
            event.setRed((float) FIRE.x);
            event.setGreen((float) FIRE.y);
            event.setBlue((float) FIRE.z);
        }
    }

    @SubscribeEvent
    public static void onDistance(ViewportEvent.RenderFog event) {
        if (here(event.getCamera()) && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN && event.getType() == FogType.NONE) {
            event.setNearPlaneDistance(CLEAR);
            event.setFarPlaneDistance(BLIND);
            event.setFogShape(FogShape.SPHERE);
            event.setCanceled(true);
        }
    }

    private static boolean here(Camera camera) {
        return Minecraft.getInstance().level != null && Places.is(Minecraft.getInstance().level)
                && camera.getFluidInCamera() == FogType.NONE;
    }
}
