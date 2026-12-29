package dev.doomforge.playtest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.NotSerializableException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * What the two games of {@link Pair} tell each other besides playing: a line of its own, inside this computer, that no
 * delay touches. It breaks as soon as one of the two is gone, whatever the reason.
 */
final class PairLine {
    /**
     * Something the second game does. It travels there, so it cannot use anything of the scene around it (its fields,
     * entities, {@code this}): only numbers and texts, and what it reaches through its own playtest.
     */
    interface Step extends Serializable {
        void play(Playtest theirs) throws Exception;
    }

    /** The same, with an answer: a number, a text, a list or an array of them. */
    interface Question<R> extends Serializable {
        R answer(Playtest theirs) throws Exception;
    }

    record Asked(long number, Question<?> question) implements Serializable {
    }

    record Answered(long number, Object answer, String failure) implements Serializable {
    }

    /** The second game is alive, and this is what it has in front. */
    record Pulse(String where) implements Serializable {
    }

    /** Where a pulse comes from when the player can play. */
    static final String IN_THE_WORLD = "in the world";

    private final DataOutputStream out;
    private final DataInputStream in;

    PairLine(Socket socket) throws IOException {
        socket.setTcpNoDelay(true);
        out = new DataOutputStream(socket.getOutputStream());
        in = new DataInputStream(socket.getInputStream());
    }

    /** @throws NotSerializableException before anything is sent, if it holds something that cannot travel */
    void say(Serializable message) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream packed = new ObjectOutputStream(bytes)) {
            packed.writeObject(message);
        }
        synchronized (out) {
            out.writeInt(bytes.size());
            bytes.writeTo(out);
            out.flush();
        }
    }

    private Object hear() throws IOException, ClassNotFoundException {
        byte[] bytes = new byte[in.readInt()];
        in.readFully(bytes);
        try (ObjectInputStream packed = new ObjectInputStream(new ByteArrayInputStream(bytes)) {
            /** The classes of the mod are not where Java looks by itself. */
            @Override
            protected Class<?> resolveClass(ObjectStreamClass wanted) throws IOException, ClassNotFoundException {
                try {
                    return Class.forName(wanted.getName(), false, PairLine.class.getClassLoader());
                } catch (ClassNotFoundException e) {
                    return super.resolveClass(wanted); // int, double and so on.
                }
            }
        }) {
            return packed.readObject();
        }
    }

    /** From another thread, until the line breaks. */
    void listen(Consumer<Object> heard, Consumer<Exception> broken) {
        Thread listener = new Thread(() -> {
            try {
                while (true) {
                    heard.accept(hear());
                }
            } catch (IOException | ClassNotFoundException | RuntimeException e) {
                broken.accept(e);
            }
        }, "playtest-pair-line");
        listener.setDaemon(true);
        listener.start();
    }
}
