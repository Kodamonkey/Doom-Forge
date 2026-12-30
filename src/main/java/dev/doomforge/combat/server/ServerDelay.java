package dev.doomforge.combat.server;

import dev.doomforge.combat.core.DelayMeter;
import dev.doomforge.combat.core.SharedClock;
import dev.doomforge.combat.net.DelayAnswerPayload;
import dev.doomforge.combat.net.DelayAskPayload;
import dev.doomforge.config.ServerConfig;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** With the new core, how far away each player is. Whoever has the world in their own computer is not. */
public final class ServerDelay {
    /** By connection, which outlives the deaths of its player. */
    private static final Map<ServerGamePacketListenerImpl, Link> LINKS = new WeakHashMap<>();

    private static final class Link {
        final DelayMeter meter = new DelayMeter();
        final SharedClock clock = new SharedClock();
    }

    private ServerDelay() {
    }

    /** Ticks that an enemy's blow waits for this player, from 0 to {@link DelayMeter#AT_MOST}. */
    public static int ticks(ServerPlayer player) {
        return ServerConfig.newCore() && LINKS.get(player.connection) instanceof Link link ? link.meter.ticks() : 0;
    }

    /** What their connection takes there and back, without a limit. */
    public static int trip(ServerPlayer player) {
        return LINKS.get(player.connection) instanceof Link link ? link.meter.trip() : 0;
    }

    /**
     * When something counts that this player has done, and which is heard now.
     *
     * @param tick when they say that it was, by their own clock
     */
    public static long made(ServerPlayer player, long tick) {
        long now = player.level().getGameTime();
        return ServerConfig.newCore() && LINKS.get(player.connection) instanceof Link link
                ? link.clock.pressed(tick, now, link.meter.ticks(), Math.max(0, link.meter.trip() - DelayMeter.AT_MOST)) : now;
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !ServerConfig.newCore()
                || player.server.isSingleplayerOwner(player.getGameProfile())) {
            return;
        }
        long now = player.level().getGameTime();
        Link link = LINKS.computeIfAbsent(player.connection, c -> new Link());
        link.meter.tick(now);
        int number = link.meter.ask(now);
        if (number != DelayMeter.NOTHING) {
            PacketDistributor.sendToPlayer(player, new DelayAskPayload(number));
        }
    }

    /** Network entry point. */
    public static void onAnswer(ServerPlayer player, DelayAnswerPayload payload) {
        long now = player.level().getGameTime();
        if (LINKS.get(player.connection) instanceof Link link && link.meter.heard(payload.number(), now)) {
            link.clock.heard(payload.tick(), link.meter.answered());
        }
    }
}
