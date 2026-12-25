package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.anim.net.PlayerAnimPayload;
import dev.doomforge.mobility.MobilityClips;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/** What each player on screen is playing, by entity id. Times are those of {@link AnimClock}. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class PlayerAnimations {
    /** Longest animation time taken from the network, in ticks. */
    private static final int MAX_ANIM_TICKS = 200;
    private static final Map<Integer, Playing> PLAYING = new HashMap<>();
    /** Loops, like a spell being held, that a dash or a jump cut short: they go on after it. */
    private static final Map<Integer, Playing> INTERRUPTED = new HashMap<>();

    /**
     * A clip on a player.
     *
     * @param offHand the off hand makes the gesture (the main one holds something): shown in a mirror
     */
    public record Playing(String id, ClipPlayback clip, boolean offHand) {}

    private PlayerAnimations() {
    }

    /** Starts a clip now with these times, blending from the one it replaces. Nothing if there is no such clip. */
    public static void play(int entityId, String clipId, int targetContact, int targetDuration) {
        start(entityId, clipId, targetContact, targetDuration, false);
    }

    /** Starts a clip now at the pace it was drawn for. */
    public static void play(int entityId, String clipId, boolean offHand) {
        start(entityId, clipId, 0, 0, offHand);
    }

    private static void start(int entityId, String clipId, int contact, int duration, boolean offHand) {
        ClipLibrary.get(clipId).ifPresent(clip -> {
            Playing before = PLAYING.get(entityId);
            if (clipId.equals(MobilityClips.HARD_LANDING) && busy(before)) {
                return;
            }
            if (clip.layer() != Layer.FULL) {
                INTERRUPTED.remove(entityId);
            } else if (before != null && before.clip.clip().loop() && !before.clip.ending(AnimClock.ticks())) {
                INTERRUPTED.put(entityId, before);
            }
            // A clip on the other side of the body has nothing to blend from.
            ClipPlayback from = before != null && before.offHand == offHand ? before.clip : null;
            PLAYING.put(entityId, new Playing(clipId, new ClipPlayback(clip, AnimClock.ticks(),
                    duration == 0 ? clip.contactTick() : contact, duration == 0 ? clip.lengthTicks() : duration,
                    from), offHand));
        });
    }

    /** In the middle of a hit or a spell, which a landing does not interrupt. */
    private static boolean busy(Playing playing) {
        return playing != null && playing.clip.clip().layer() != Layer.FULL && !playing.clip.ending(AnimClock.ticks());
    }

    /** Lets this clip fade out from now, if it is still the one playing. */
    public static void stop(int entityId, String clipId) {
        Playing waiting = INTERRUPTED.get(entityId);
        if (waiting != null && waiting.id.equals(clipId)) {
            INTERRUPTED.remove(entityId);
        }
        Playing playing = PLAYING.get(entityId);
        if (playing != null && playing.id.equals(clipId)) {
            playing.clip.stop(AnimClock.ticks());
        }
    }

    public static Optional<Playing> get(int entityId) {
        return Optional.ofNullable(PLAYING.get(entityId));
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onPayload(PlayerAnimPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level == null ? null : mc.level.getEntity(payload.entityId());
        if (entity == null || entity == mc.player) {
            return;
        }
        if (payload.stop()) {
            stop(payload.entityId(), payload.clip());
        } else {
            int duration = Mth.clamp(payload.durationTicks(), 0, MAX_ANIM_TICKS);
            start(payload.entityId(), payload.clip(), Mth.clamp(payload.contactTick(), 0, duration), duration,
                    payload.offHand());
        }
    }

    /** Once what cut in is ending. */
    private static boolean resume(int entityId, Playing loop, double now) {
        Playing cutIn = PLAYING.get(entityId);
        if (cutIn != null && !cutIn.clip.ending(now)) {
            return false;
        }
        ClipPlayback from = cutIn != null && cutIn.offHand == loop.offHand ? cutIn.clip : null;
        PLAYING.put(entityId, new Playing(loop.id, loop.clip.resumed(now, from), loop.offHand));
        return true;
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        double now = AnimClock.ticks();
        INTERRUPTED.entrySet().removeIf(e -> resume(e.getKey(), e.getValue(), now));
        // A tick late, for whoever follows a clip a little behind (the second dagger). Finished, it shows nothing.
        PLAYING.values().removeIf(p -> p.clip.finished(now - 1));
    }

    /** A loop would go on for ever on a player who walks out of sight and comes back. */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            PLAYING.remove(event.getEntity().getId());
            INTERRUPTED.remove(event.getEntity().getId());
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        PLAYING.clear();
        INTERRUPTED.clear();
    }
}
