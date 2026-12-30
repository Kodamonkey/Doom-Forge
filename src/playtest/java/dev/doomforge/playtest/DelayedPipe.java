package dev.doomforge.playtest;

import dev.doomforge.playtest.core.LateWay;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import java.util.concurrent.TimeUnit;
import net.minecraft.network.HandlerNames;

/**
 * A long way between the server and one player, put at the end of the server: what the player says is heard late, and
 * what they are told leaves late. Everything keeps its order, also the farewell of a kick and the end of the connection
 * after it, so the player still reads why.
 */
final class DelayedPipe extends ChannelDuplexHandler {
    private static final String NAME = "playtest_delay";
    private static final long TICK_NANOS = TimeUnit.MILLISECONDS.toNanos(50);

    private volatile int ticks;
    private LateWay in;
    private LateWay out;

    /** @param ticks each way; 0 leaves it as it was */
    static void set(Channel channel, int ticks) {
        DelayedPipe pipe = channel.pipeline().get(DelayedPipe.class);
        if (pipe == null) {
            if (ticks == 0) {
                return;
            }
            pipe = new DelayedPipe();
            channel.pipeline().addBefore(HandlerNames.PACKET_HANDLER, NAME, pipe);
        }
        pipe.ticks = ticks;
    }

    @Override
    public void handlerAdded(ChannelHandlerContext context) {
        LateWay.Clock clock = new LateWay.Clock() {
            @Override
            public long now() {
                return System.nanoTime();
            }

            @Override
            public void after(long nanos, Runnable job) {
                context.executor().schedule(job, nanos, TimeUnit.NANOSECONDS);
            }
        };
        in = new LateWay(clock);
        out = new LateWay(clock);
    }

    @Override
    public void channelRead(ChannelHandlerContext context, Object message) {
        in.travel(ticks * TICK_NANOS, () -> context.fireChannelRead(message));
    }

    @Override
    public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
        out.travel(ticks * TICK_NANOS, () -> {
            context.write(message, promise);
            context.flush(); // The one that came with it may be long gone.
        });
    }
}
