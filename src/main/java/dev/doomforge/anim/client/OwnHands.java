package dev.doomforge.anim.client;

import dev.doomforge.DoomForge;
import dev.doomforge.anim.BodyClips;
import dev.doomforge.anim.client.PlayerAnimations.Playing;
import dev.doomforge.anim.core.Blend;
import dev.doomforge.anim.core.ClipPlayback;
import dev.doomforge.anim.core.FpPart;
import dev.doomforge.anim.core.HandView;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.gear.client.SecondDagger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** With the new core: the weapons in the player's own view, following what their body plays. */
@EventBusSubscriber(modid = DoomForge.MOD_ID, value = Dist.CLIENT)
final class OwnHands {
    /** Ticks that a second blade goes behind the first one when it does the same. */
    private static final double BEHIND = 0.75;
    /** How much of it comes or goes in a tick. */
    private static final double CATCH_UP = 0.25;

    private static HandView weapon = new HandView();
    /** The other one of two blades, on a clock of its own: {@link #late}. */
    private static HandView second = new HandView();
    /** Holds the weapon out to the hand that casts. */
    private static HandView offer = new HandView();
    private static double lateBefore = BEHIND;
    private static double late = BEHIND;
    private static long tick = -1;

    private OwnHands() {
    }

    static WeaponMoves weapon(LocalPlayer player, double now) {
        follow(player);
        return WeaponMoves.of(weapon, false, now);
    }

    /** @param own the moment in the clock of that hand: {@link #ownTime} */
    static WeaponMoves second(LocalPlayer player, double own) {
        follow(player);
        return WeaponMoves.of(second, true, own);
    }

    static WeaponMoves offer(LocalPlayer player, double now) {
        follow(player);
        return WeaponMoves.of(offer, false, now);
    }

    /** What time it is for the second blade. It never goes back. */
    static double ownTime(float partialTick) {
        return AnimClock.ticks() + partialTick - (lateBefore + (late - lateBefore) * partialTick);
    }

    /** Also from outside, so that coming back to this view it is on time. After everything that starts a clip. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClientTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !ServerConfig.newCore()) {
            forget();
            return;
        }
        if (tick != AnimClock.ticks()) {
            tick = AnimClock.ticks();
            lateBefore = late;
            ClipPlayback clip = second.playing().orElse(null);
            // With a movement of its own it is where that says, neither before nor after.
            double wanted = clip != null && clip.clip().twoHanded() ? 0 : BEHIND;
            late += Math.clamp(wanted - late, -CATCH_UP, CATCH_UP);
        }
        follow(player);
    }

    private static void follow(LocalPlayer player) {
        double now = AnimClock.ticks();
        LayeredBody body = PlayerAnimations.body(player.getId());
        Playing moves = body == null ? null : body.weapon().orElse(null);
        boolean pair = SecondDagger.held(player);
        turn(weapon, moves, pair, now);
        turn(second, moves, pair, now - lateBefore);
        turn(offer, body == null ? null : body.gesture().filter(Playing::offHand)
                .filter(p -> p.clip().clip().firstPerson().containsKey(FpPart.ITEM)).orElse(null), false, now);
    }

    private static void turn(HandView view, Playing to, boolean pair, double now) {
        if (to == null) {
            view.rest(now);
        } else if (view.playing().orElse(null) != to.clip()) {
            Blend blend = BodyClips.blend(to.id());
            view.play(to.clip(), blend.ticks(to.clip().clip()), now);
        } else {
            view.tick(now, pair);
        }
    }

    private static void forget() {
        weapon = new HandView();
        second = new HandView();
        offer = new HandView();
    }

    /** The clock goes on, but none of this is of the next world. */
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        forget();
    }
}
