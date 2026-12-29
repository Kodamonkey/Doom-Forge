package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.BodyClips;
import dev.doomforge.anim.core.BodyHalf;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.Layer;
import dev.doomforge.anim.net.PlayerAnimPayload;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.sorcery.SpellClips;
import java.util.HashMap;
import java.util.List;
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
import net.neoforged.neoforge.event.level.LevelEvent;

/** What each player on screen is playing, by entity id. Times are those of {@link AnimClock}. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
public final class PlayerAnimations {
    /** Longest animation time taken from the network, in ticks. */
    private static final int MAX_ANIM_TICKS = 200;
    private static final Map<Integer, Playing> PLAYING = new HashMap<>();
    /** Loops, like a spell being held, that a dash, a jump or a short spell cut into: they go on after it. */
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
            if (busy(before) && (clipId.equals(MobilityClips.HARD_LANDING)
                    || MobilityClips.isLeap(clipId) && !before.clip.clip().loop())) {
                return;
            }
            double tick = AnimClock.ticks();
            Playing hand = clip.gesture() ? gesture(entityId).orElse(null) : null;
            boolean hit = clip.layer() != Layer.FULL && !clip.gesture();
            if (clip.loop() || hit || releases(clipId, before) || releases(clipId, INTERRUPTED.get(entityId))) {
                INTERRUPTED.remove(entityId);
            } else if (before != null && before.clip.clip().loop() && !before.clip.ending(tick)) {
                INTERRUPTED.put(entityId, before);
            } else if (busy(before) && clip.layer() == Layer.FULL) {
                // A dash in a short spell that had cut into a held one: the hand goes back to that one now.
                INTERRUPTED.computeIfPresent(entityId, (id, loop) -> resumed(loop, before, tick));
            }
            int contactTick = duration == 0 ? clip.contactTick() : contact;
            int durationTicks = duration == 0 ? clip.lengthTicks() : duration;
            ClipPlayback now = before != null && before.offHand != offHand
                    ? ClipPlayback.onTheOtherSide(clip, tick, contactTick, durationTicks, before.clip)
                    : new ClipPlayback(clip, tick, contactTick, durationTicks,
                            before == null ? null : before.clip);
            if (hand != null && hand != before && hand.offHand == offHand) {
                now.takeFirstPerson(hand.clip, tick); // The dash moved the body, but this hand never left the view.
            }
            if (ServerConfig.newCore()) {
                now.unwinding();
            }
            PLAYING.put(entityId, new Playing(clipId, now, offHand));
        });
    }

    /** Whether this clip is how that loop ends: the spell that was being held leaves the hand. */
    private static boolean releases(String clipId, Playing loop) {
        return loop != null && SpellClips.releases(clipId, loop.id);
    }

    /**
     * In the middle of a hit or a spell. A landing does not interrupt it, and neither does a double jump unless
     * the spell is only being held: the blow lands all the same, so it has to be seen.
     */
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

    /** The same for whatever this half of the body is playing. */
    public static void stop(int entityId, BodyHalf half) {
        for (Map<Integer, Playing> clips : List.of(INTERRUPTED, PLAYING)) {
            Playing playing = clips.get(entityId);
            if (playing != null && BodyClips.half(playing.id) == half) {
                stop(entityId, playing.id);
            }
        }
    }

    /** An impact: what this player is playing all but stops for so many ticks, and then catches up. */
    public static void hold(int entityId, float ticks) {
        double now = AnimClock.ticks();
        get(entityId).map(Playing::clip).filter(clip -> !clip.warning(now)).ifPresent(clip -> clip.hold(now, ticks));
    }

    public static Optional<Playing> get(int entityId) {
        return Optional.ofNullable(PLAYING.get(entityId));
    }

    /**
     * The gesture its hand is making. A dash or a jump moves the whole body, but the hand goes on with the spell
     * it holds.
     */
    public static Optional<Playing> gesture(int entityId) {
        return get(entityId).filter(p -> p.clip.clip().gesture())
                .or(() -> Optional.ofNullable(INTERRUPTED.get(entityId)).filter(p -> p.clip.clip().gesture()));
    }

    /** The loop that a spell or a dash has cut into and that goes on after it. */
    public static Optional<Playing> waiting(int entityId) {
        return Optional.ofNullable(INTERRUPTED.get(entityId));
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onPayload(PlayerAnimPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level == null ? null : mc.level.getEntity(payload.entityId());
        if (entity == null || entity == mc.player) {
            return;
        }
        if (payload.stop() && payload.clip().equals(PlayerAnimPayload.ANY)) {
            stop(payload.entityId(), payload.half());
        } else if (payload.stop()) {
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
        PLAYING.put(entityId, resumed(loop, cutIn, now));
        return true;
    }

    private static Playing resumed(Playing loop, Playing cutIn, double now) {
        return new Playing(loop.id, loop.clip.resumed(now, cutIn == null ? null : cutIn.clip,
                cutIn != null && cutIn.offHand != loop.offHand), loop.offHand);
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

    /** Changing dimension, Minecraft drops the old level without a word about the players in it. */
    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            clear();
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    private static void clear() {
        PLAYING.clear();
        INTERRUPTED.clear();
    }
}
