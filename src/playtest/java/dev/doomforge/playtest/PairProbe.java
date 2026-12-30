package dev.doomforge.playtest;

import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.HandlerThread;

/** Carries the time it was sent, by the clock of the computer, which is the same for both games of {@link Pair}. */
record PairProbe(long sent) implements CustomPacketPayload {
    private static final Type<PairProbe> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("doomforge_playtest", "pair_probe"));
    private static final StreamCodec<ByteBuf, PairProbe> CODEC = ByteBufCodecs.VAR_LONG.map(PairProbe::new, PairProbe::sent);
    /** The milliseconds that each one that has reached this game was on its way. */
    private static final Queue<Long> TOOK = new ConcurrentLinkedQueue<>();

    static PairProbe now() {
        return new PairProbe(System.currentTimeMillis());
    }

    static void register(IEventBus modBus) {
        // Heard where it arrives: no waiting for the next tick.
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").executesOn(HandlerThread.NETWORK)
                .playBidirectional(TYPE, CODEC, PairProbe::arrived));
    }

    private static void arrived(PairProbe probe, IPayloadContext context) {
        TOOK.add(System.currentTimeMillis() - probe.sent);
    }

    /** From the fastest to the slowest, and forgets them. */
    static long[] took() {
        long[] took = TOOK.stream().mapToLong(Long::longValue).toArray();
        TOOK.clear();
        Arrays.sort(took);
        return took;
    }

    @Override
    public Type<PairProbe> type() {
        return TYPE;
    }
}
