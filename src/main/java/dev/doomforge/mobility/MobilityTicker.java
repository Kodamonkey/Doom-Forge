package dev.doomforge.mobility;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.server.ServerPlunge;
import dev.doomforge.foe.SenseHooks;
import dev.doomforge.foe.core.Noise;
import dev.doomforge.mobility.core.Landing;
import dev.doomforge.mobility.core.Tumble.Kind;
import dev.doomforge.mobility.server.ServerMobility;
import dev.doomforge.mobility.server.ServerTumble;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerFlyableFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Tracks landings, air time and the glide. Common code: the tick listener runs on both logical sides. */
public final class MobilityTicker {
    private MobilityTicker() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        boolean grounded = FactsReader.groundedForTick(player);
        MobilityAttachments.state(player).tickGround(grounded);
        if (grounded) {
            CombatAttachments.data(player).landed();
        }
        if (player instanceof ServerPlayer serverPlayer) {
            QuickFeet.tick(serverPlayer);
            ServerMobility.tick(serverPlayer);
        }
    }

    /**
     * Fired when the server processes the movement packet that lands the player, so a one-tick
     * landing is never missed by the per-tick check.
     */
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (MobilityAttachments.state(player).softly(player.level().getGameTime())) {
                event.setDamageMultiplier(0);
            }
            boolean plunged = ServerPlunge.landed(player);
            if (plunged) {
                event.setDamageMultiplier(0);
                SenseHooks.noise(player, Noise.PLUNGE);
            }
            Kind roll = plunged ? Kind.NONE : ServerTumble.land(player, event.getDistance(), event.getDamageMultiplier());
            if (roll != Kind.NONE) {
                event.setDamageMultiplier(event.getDamageMultiplier() * roll.damage());
            }
            recordLanding(player, event.getDistance(), event.getDamageMultiplier(), plunged || roll != Kind.NONE);
        }
    }

    public static void onFlyableFall(PlayerFlyableFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            recordLanding(player, event.getDistance(), event.getMultiplier(), ServerPlunge.landed(player));
        }
    }

    private static void recordLanding(ServerPlayer player, float distance, float multiplier, boolean ownGesture) {
        MobilityAttachments.state(player).land();
        MobilityAttachments.landing(player).time = player.level().getGameTime();
        if (!ownGesture && Landing.isHard(distance, multiplier)) {
            AnimNetwork.show(player, MobilityClips.HARD_LANDING, false);
        }
    }

    /** Game time of the last landing seen through a fall event, or -1 if none. */
    public static long lastServerLanding(ServerPlayer player) {
        return MobilityAttachments.landing(player).time;
    }
}
