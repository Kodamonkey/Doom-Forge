package dev.doomforge.murk.client;

import dev.doomforge.DoomForge;
import dev.doomforge.murk.Murk;
import dev.doomforge.murk.MurkAttachments;
import dev.doomforge.murk.core.Haze;
import dev.doomforge.murk.net.MurkViewPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** What the player sees of the fog right now. Everything drawn for it takes its strength and its colour from here. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class ClientMurk {
    /** Further than anybody runs in a tick: it was a teleport, and the fog is there at once. */
    private static final double JUMP = 24;
    private static final Vec3 DAY = new Vec3(0.55, 0.51, 0.60);
    private static final Vec3 NIGHT = new Vec3(0.105, 0.095, 0.135);
    private static final Vec3 GOLDEN_DAY = new Vec3(0.98, 0.83, 0.53);
    private static final Vec3 GOLDEN_NIGHT = new Vec3(0.34, 0.24, 0.13);
    /** Of the light outside, what is left in a cave the fog has filled. */
    private static final float DARKEST = 0.22F;

    private static Level level;
    private static Vec3 eyes = Vec3.ZERO;
    private static float shown;
    private static float shownBefore;
    private static float gold;
    private static float goldBefore;
    private static float sky = 1;
    private static float skyBefore = 1;
    /** For the frame being drawn. */
    private static float frameShown;
    private static float frameGold;
    private static Vec3 frameColour = DAY;

    private ClientMurk() {
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onView(MurkViewPayload payload) {
        ClientLevel now = Minecraft.getInstance().level;
        if (now != null && now.dimension() == Level.OVERWORLD) {
            now.setData(MurkAttachments.VIEW, payload.view());
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.getCameraEntity() == null || mc.isPaused()) {
            return;
        }
        Vec3 at = mc.getCameraEntity().getEyePosition();
        float target = (float) Murk.veil(mc.level, at.x, at.y, at.z);
        float targetGold = Murk.golden(mc.level) ? 1 : 0;
        float targetSky = Math.max(DARKEST, mc.level.getBrightness(LightLayer.SKY, BlockPos.containing(at)) / 15F);
        shownBefore = shown;
        goldBefore = gold;
        skyBefore = sky;
        if (mc.level != level || at.distanceToSqr(eyes) > JUMP * JUMP) {
            level = mc.level;
            shown = shownBefore = target;
            gold = goldBefore = targetGold;
            sky = skyBefore = targetSky;
        } else {
            shown = Haze.approach(shown, target);
            gold = Haze.approach(gold, targetGold);
            sky += (targetSky - sky) * 0.08F;
        }
        eyes = at;
    }

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        ClientLevel now = Minecraft.getInstance().level;
        if (now == null) {
            level = null;
            frameShown = 0;
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        frameShown = now == level ? Mth.lerp(partial, shownBefore, shown) : 0;
        frameGold = Mth.lerp(partial, goldBefore, gold);
        float light = (now.getSkyDarken(partial) - 0.2F) / 0.8F;
        frameColour = NIGHT.lerp(DAY, light).lerp(GOLDEN_NIGHT.lerp(GOLDEN_DAY, light), frameGold);
    }

    /** How much of the fog the eyes are in, from 0 to 1. Changes over two seconds. */
    static float shown() {
        return frameShown;
    }

    /** 1 after the ending. */
    static float gold() {
        return frameGold;
    }

    /** Under the open sky at this hour. */
    static Vec3 colour() {
        return frameColour;
    }

    /** Where the eyes are: a cave does not glow. */
    static Vec3 colourHere() {
        return frameColour.scale(Mth.lerp(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false),
                skyBefore, sky));
    }
}
