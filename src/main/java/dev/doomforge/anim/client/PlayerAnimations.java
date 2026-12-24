package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.core.ClipPlayback;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** What each player on screen is playing, by entity id. Times are those of {@link AnimClock}. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class PlayerAnimations {
    private static final Map<Integer, ClipPlayback> PLAYING = new HashMap<>();

    private PlayerAnimations() {
    }

    /** Starts a clip now, blending from the one it replaces. Does nothing if there is no such clip. */
    public static void play(int entityId, String clipId, int targetContact, int targetDuration) {
        ClipLibrary.get(clipId).ifPresent(clip -> PLAYING.put(entityId, new ClipPlayback(clip, AnimClock.ticks(),
                targetContact, targetDuration, PLAYING.get(entityId))));
    }

    /** Lets the current clip, if any, fade out from now. */
    public static void stop(int entityId) {
        ClipPlayback playing = PLAYING.get(entityId);
        if (playing != null) {
            playing.stop(AnimClock.ticks());
        }
    }

    public static Optional<ClipPlayback> get(int entityId) {
        return Optional.ofNullable(PLAYING.get(entityId));
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        PLAYING.values().removeIf(p -> p.finished(AnimClock.ticks()));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        PLAYING.clear();
    }
}
