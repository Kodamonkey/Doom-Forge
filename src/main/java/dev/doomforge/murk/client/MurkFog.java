package dev.doomforge.murk.client;

import com.mojang.blaze3d.shaders.FogShape;
import dev.doomforge.DoomForge;
import dev.doomforge.murk.core.Haze;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** The fog from inside: how far one sees and what is left of the sky. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class MurkFog {
    /** The game's own dome is some 16 blocks above the eyes: closed by then, no blue is left. */
    private static final float SKY = 12;
    /** Not all of it: the sun is still a pale stain. */
    private static final float VEIL = 0.94F;

    private MurkFog() {
    }

    /** Low, to go after other mods' fog. Cancelling is what makes the values count. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDistance(ViewportEvent.RenderFog event) {
        float shown = ClientMurk.shown();
        if (shown <= 0 || event.getType() != FogType.NONE) {
            return;
        }
        float gold = ClientMurk.gold();
        float clear = Mth.lerp(gold, Haze.CLEAR, Haze.GOLDEN_CLEAR);
        float blind = Mth.lerp(gold, Haze.BLIND, Haze.GOLDEN_BLIND);
        if (event.getMode() == FogRenderer.FogMode.FOG_SKY) {
            clear = 0;
            blind = Mth.lerp(gold, SKY, SKY * 2);
        }
        event.setNearPlaneDistance(Haze.distance(event.getNearPlaneDistance(), clear, shown));
        event.setFarPlaneDistance(Haze.distance(event.getFarPlaneDistance(), blind, shown));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onColour(ViewportEvent.ComputeFogColor event) {
        float shown = ClientMurk.shown();
        if (shown <= 0 || !seesIt(event.getCamera())) {
            return;
        }
        Vec3 colour = ClientMurk.colourHere();
        event.setRed(Mth.lerp(shown, event.getRed(), (float) colour.x));
        event.setGreen(Mth.lerp(shown, event.getGreen(), (float) colour.y));
        event.setBlue(Mth.lerp(shown, event.getBlue(), (float) colour.z));
    }

    /** Under water, or blind, there is something else in the way. */
    private static boolean seesIt(Camera camera) {
        return camera.getFluidInCamera() == FogType.NONE && !(camera.getEntity() instanceof LivingEntity e
                && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS)));
    }

    /** Sun, moon and stars are drawn without fog: this goes over them, before the land. */
    @SubscribeEvent
    public static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || ClientMurk.shown() <= 0
                || !seesIt(event.getCamera())) {
            return;
        }
        Vec3 c = ClientMurk.colourHere();
        float alpha = ClientMurk.shown() * Mth.lerp(ClientMurk.gold(), VEIL, 0.6F);
        SkyVeil.draw(event.getModelViewMatrix(), c, alpha);
    }
}
