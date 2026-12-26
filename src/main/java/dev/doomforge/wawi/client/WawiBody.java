package dev.doomforge.wawi.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.anim.client.PlayerAnimations;
import dev.doomforge.wawi.WawiClips;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * The only door to what the wawi branch draws. {@link #play} starts a clip of {@link WawiClips} on the local player; those of
 * the others arrive as any other clip does. The trails of the blades and the sparks of the crossing come with the clip.
 */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class WawiBody {
    /** Between these ticks of the back edge the view goes round. The clip is drawn for it. */
    private static final double TURN_FROM = 1;
    private static final double TURN_TO = 3.6;

    private static double turnStart = -1;
    private static float turnBy;
    private static float turned;

    private WawiBody() {
    }

    /** One of {@link WawiClips} on the local player, at the pace it was drawn for. */
    public static void play(String clip) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            PlayerAnimations.play(player.getId(), clip, false);
        }
    }

    /**
     * The back edge: the clip and the view of the local player, which goes round to the left while the body passes. Whoever
     * calls moves the player. The mouse is still theirs meanwhile.
     *
     * @param facing where to look at the end, in Minecraft's degrees: at the enemy from the other side
     */
    public static void backEdge(float facing) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        play(WawiClips.BACK_EDGE);
        // To the left is towards smaller angles.
        turnBy = -Mth.positiveModulo(player.getYRot() - facing, 360);
        if (turnBy < -270) {
            turnBy += 360; // Little more than nothing to the right.
        }
        turned = 0;
        turnStart = AnimClock.ticks();
    }

    /**
     * The cut that flies: call it when the wind blade makes contact. It ends sooner against a wall. It is only light: whoever
     * hurts with it may give a shorter range to end it on somebody.
     *
     * @param range blocks it flies
     * @param speed blocks in a tick
     */
    public static void airCut(Vec3 from, Vec3 way, double range, double speed) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || speed <= 0 || way.lengthSqr() < 1.0E-8) {
            return;
        }
        HitResult wall = mc.level.clip(new ClipContext(from, from.add(way.normalize().scale(range)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, mc.player));
        WawiLights.cut(from, way, wall.getType() == HitResult.Type.MISS ? range : wall.getLocation().distanceTo(from), speed);
    }

    /** Minecraft reads where the local player looks once per image, so it is turned at that pace. */
    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (turnStart < 0 || player == null) {
            return;
        }
        double tick = AnimClock.ticks() + event.getPartialTick().getGameTimeDeltaPartialTick(false) - turnStart;
        float share = (float) Mth.clamp((tick - TURN_FROM) / (TURN_TO - TURN_FROM), 0, 1);
        float now = turnBy * share * share * (3 - 2 * share);
        player.setYRot(player.getYRot() + now - turned);
        player.yRotO += now - turned;
        turned = now;
        if (share >= 1 || !PlayerAnimations.get(player.getId()).map(p -> p.id().equals(WawiClips.BACK_EDGE)).orElse(false)) {
            turnStart = -1;
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        turnStart = -1;
    }
}
