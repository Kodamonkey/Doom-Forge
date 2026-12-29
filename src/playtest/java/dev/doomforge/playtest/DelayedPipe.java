package dev.doomforge.playtest;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import java.util.ArrayDeque;
import java.util.Queue;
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
    private final Way in = new Way();
    private final Way out = new Way();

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
    public void channelRead(ChannelHandlerContext context, Object message) {
        in.travel(context, () -> context.fireChannelRead(message));
    }

    @Override
    public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
        out.travel(context, () -> context.write(message, promise));
    }

    /** One of the two directions. Only the thread of the channel touches it. */
    private final class Way {
        private final Queue<Late> waiting = new ArrayDeque<>();

        /** They arrive in their order, also when the way gets shorter with some still on it. */
        void travel(ChannelHandlerContext context, Runnable arrival) {
            if (ticks == 0 && waiting.isEmpty()) {
                arrival.run();
                return;
            }
            waiting.add(new Late(arrival, System.nanoTime() + ticks * TICK_NANOS));
            if (waiting.size() == 1) {
                next(context);
            }
        }

        private void next(ChannelHandlerContext context) {
            context.executor().schedule(() -> {
                waiting.remove().arrival.run();
                context.flush(); // The one that came with it is long gone.
                if (!waiting.isEmpty()) {
                    next(context);
                }
            }, Math.max(0, waiting.element().arrives - System.nanoTime()), TimeUnit.NANOSECONDS);
        }
    }

    private record Late(Runnable arrival, long arrives) {
    }
}
