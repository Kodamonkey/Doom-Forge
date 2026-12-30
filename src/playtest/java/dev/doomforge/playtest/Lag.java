package dev.doomforge.playtest;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.HandlerNames;

/** A slow connection between the game and its own server: everything each one hears comes some ticks late. */
final class Lag extends ChannelInboundHandlerAdapter {
    private static final String NAME = "playtest_lag";
    private static final long TICK_NANOS = TimeUnit.MILLISECONDS.toNanos(50);

    private volatile int ticks;
    /** Those still on their way, with when each one arrives. Only the thread of the channel touches them. */
    private final Queue<Late> waiting = new ArrayDeque<>();

    private record Late(Object message, long arrives) {
    }

    /** @param ticks each way; 0 puts it back as it was */
    static void set(Playtest t, int ticks) {
        on(t.mc.getConnection().getConnection().channel(), ticks);
        on(toServer(t), ticks);
    }

    /** Where the server hears the player. */
    static Channel toServer(Playtest t) {
        return t.server(p -> p.connection.getConnection().channel());
    }

    /** Only one way, from now on. */
    static void on(Channel channel, int ticks) {
        Lag lag = channel.pipeline().get(Lag.class);
        if (lag == null) {
            lag = new Lag();
            channel.pipeline().addBefore(HandlerNames.PACKET_HANDLER, NAME, lag);
        }
        lag.ticks = ticks;
    }

    /** They come in their order, also when the connection gets faster with some still on their way. */
    @Override
    public void channelRead(ChannelHandlerContext to, Object message) {
        if (ticks == 0 && waiting.isEmpty()) {
            to.fireChannelRead(message);
            return;
        }
        waiting.add(new Late(message, System.nanoTime() + ticks * TICK_NANOS));
        if (waiting.size() == 1) {
            next(to);
        }
    }

    private void next(ChannelHandlerContext to) {
        to.executor().schedule(() -> {
            to.fireChannelRead(waiting.remove().message);
            if (!waiting.isEmpty()) {
                next(to);
            }
        }, Math.max(0, waiting.element().arrives - System.nanoTime()), TimeUnit.NANOSECONDS);
    }
}
