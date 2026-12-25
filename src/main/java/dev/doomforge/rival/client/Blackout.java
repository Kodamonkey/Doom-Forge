package dev.doomforge.rival.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.doomforge.DoomForge;
import dev.doomforge.murk.client.SkyVeil;
import dev.doomforge.murk.core.Haze;
import dev.doomforge.rival.Ysra;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/**
 * The dark of Ysra. The land is lost a few blocks from the eyes; whoever is alive, what they cast and her runes are not.
 * Nothing says when it ends: every tick it asks whether there is a living Ysra in the dark near the eyes, so that dying,
 * leaving, coming back or beating her can never leave anybody without light.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class Blackout {
    /** Fog that begins behind the eyes: the floor at one's feet is dim and the edge of the tower is still there. */
    private static final float NEAR = -7;
    private static final float FAR = 13;
    /** Without fog, for whoever is drawn over it. */
    private static final float CLEAR = 100_000;
    /** Blocks beyond her floor, and below it, that are dark too. */
    private static final double AROUND = 6;
    private static final double BELOW = 3;
    private static final float TICKS = 24;
    private static final double JUMP = 24;
    private static final Vec3 BLACK = new Vec3(0.012, 0.008, 0.02);

    private static final List<Ysra> ALL = new ArrayList<>();
    private static Level level;
    private static Vec3 eyes = Vec3.ZERO;
    private static float shown;
    private static float before;
    private static float start;
    private static float end;
    private static boolean swapped;

    private Blackout() {
    }

    static List<Ysra> all() {
        return ALL;
    }

    /** How dark it is, from 0 to 1. */
    public static float shown(float partialTick) {
        return Minecraft.getInstance().level == level ? Mth.lerp(partialTick, before, shown) : 0;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof Ysra ysra) {
            ALL.add(ysra);
        }
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof Ysra ysra) {
            ALL.remove(ysra);
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getCameraEntity() == null) {
            ALL.clear();
            level = null;
            shown = before = 0;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ALL.removeIf(one -> one.isRemoved() || one.level() != mc.level);
        Vec3 at = mc.getCameraEntity().getEyePosition();
        float target = ALL.stream().anyMatch(one -> covers(one, at)) ? 1 : 0;
        before = shown;
        if (mc.level != level || at.distanceToSqr(eyes) > JUMP * JUMP) {
            shown = before = target;
        } else {
            shown = shown < target ? Math.min(target, shown + 1 / TICKS) : Math.max(target, shown - 1 / TICKS);
        }
        level = mc.level;
        eyes = at;
    }

    private static boolean covers(Ysra ysra, Vec3 at) {
        if (!ysra.dark() || !ysra.isAlive()) {
            return false;
        }
        Ysra.Floor floor = ysra.floor();
        double reach = floor.radius() + AROUND;
        double x = at.x - floor.middle().x;
        double z = at.z - floor.middle().z;
        return x * x + z * z < reach * reach && at.y > floor.middle().y - BELOW && at.y < floor.middle().y + 2 * reach;
    }

    /** After everybody else's fog, whatever they decided: it only brings it closer. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDistance(ViewportEvent.RenderFog event) {
        float dark = shown((float) event.getPartialTick());
        if (dark <= 0 || event.getType() != FogType.NONE) {
            return;
        }
        event.setNearPlaneDistance(Mth.lerp(dark, Math.min(event.getNearPlaneDistance(), 40), NEAR));
        event.setFarPlaneDistance(Haze.distance(event.getFarPlaneDistance(), FAR, dark));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onColour(ViewportEvent.ComputeFogColor event) {
        float dark = shown((float) event.getPartialTick());
        if (dark > 0) {
            event.setRed(Mth.lerp(dark, event.getRed(), (float) BLACK.x));
            event.setGreen(Mth.lerp(dark, event.getGreen(), (float) BLACK.y));
            event.setBlue(Mth.lerp(dark, event.getBlue(), (float) BLACK.z));
        }
    }

    /** The land is drawn in the fog; then the living and what flies are drawn without it. */
    @SubscribeEvent
    public static void onStage(RenderLevelStageEvent event) {
        float dark = shown(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (dark <= 0) {
            return;
        }
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY) {
            SkyVeil.draw(event.getModelViewMatrix(), BLACK, dark);
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS
                || stage == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            lift();
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES
                || stage == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            fall();
        }
    }

    private static void lift() {
        if (!swapped) {
            start = RenderSystem.getShaderFogStart();
            end = RenderSystem.getShaderFogEnd();
            swapped = true;
        }
        RenderSystem.setShaderFogStart(CLEAR);
        RenderSystem.setShaderFogEnd(CLEAR * 2);
    }

    private static void fall() {
        if (swapped) {
            RenderSystem.setShaderFogStart(start);
            RenderSystem.setShaderFogEnd(end);
            swapped = false;
        }
    }
}
