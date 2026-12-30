package dev.doomforge.playtest;

import com.mojang.logging.LogUtils;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.NotSerializableException;
import java.io.Serializable;
import java.net.InetAddress;
import java.net.Socket;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;
import org.slf4j.Logger;

/** The second game of {@link Pair}: it does what the first one says, and does not outlive it. */
final class Guest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int PULSE = 5;

    private final Playtest t;
    private final PairLine line;
    private final Queue<PairLine.Asked> asked = new ConcurrentLinkedQueue<>();
    private boolean ready;
    private int ticks;

    Guest(Playtest t) {
        this.t = t;
        try {
            Socket socket = new Socket(InetAddress.getLoopbackAddress(), Integer.getInteger(Pair.LINE));
            new DataOutputStream(socket.getOutputStream()).writeUTF(System.getenv(Pair.PASSWORD));
            line = new PairLine(socket);
        } catch (IOException e) {
            leave(e); // An exception here would keep the game open on the error screen of NeoForge.
            throw new IllegalStateException(e);
        }
        line.listen(message -> asked.add((PairLine.Asked) message), Guest::leave);
    }

    /** Nobody would close this game otherwise. */
    private static void leave(Exception why) {
        LOGGER.warn("The first game is gone", why);
        Runtime.getRuntime().halt(1);
    }

    void tick() {
        if (!ready) {
            ready = t.takeOver();
            return;
        }
        t.follow();
        for (PairLine.Asked next = asked.poll(); next != null; next = asked.poll()) {
            say(answer(next));
        }
        if (ticks++ % PULSE == 0) {
            say(new PairLine.Pulse(t.where()));
        }
    }

    private PairLine.Answered answer(PairLine.Asked asked) {
        try {
            return new PairLine.Answered(asked.number(), asked.question().answer(t), null);
        } catch (Throwable e) {
            LOGGER.error("The second game could not do it", e);
            return new PairLine.Answered(asked.number(), null, e + " at " + Stream.of(e.getStackTrace()).limit(3).toList());
        }
    }

    private void say(Serializable message) {
        try {
            line.say(message);
        } catch (NotSerializableException e) {
            say(new PairLine.Answered(((PairLine.Answered) message).number(), null, "an answer that cannot travel: " + e.getMessage()));
        } catch (IOException e) {
            leave(e);
        }
    }
}
