package dev.doomforge.playtest;

import com.mojang.logging.LogUtils;
import java.io.DataInputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.util.HttpUtil;
import org.slf4j.Logger;

/**
 * A second game with a player of its own, for what one game cannot show: {@code runPlaytestPair}. The first one starts
 * it, opens its world to it as "Open to LAN" does and tells it what to do ({@link Other}); the second one is a
 * {@link Guest}. If one of the two dies, hangs or never gets in, the playtest fails saying so and none is left open.
 */
final class Pair {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ROLE = System.getProperty("doomforge.playtest.pair", "");
    static final boolean FIRST = ROLE.equals("host");
    static final boolean SECOND = ROLE.equals("guest");
    /** Where the second game finds the {@link PairLine}, and what it says there so that nobody else is listened to. */
    static final String LINE = "doomforge.playtest.pair.line";
    static final String PASSWORD = "DOOMFORGE_PLAYTEST_PAIR";
    /** The name of the second player. The first one is called Dev. */
    static final String NAME = "Second";

    private static final long STARTS_WITHIN = TimeUnit.MINUTES.toNanos(6);
    private static final long SILENT_AT_MOST = TimeUnit.SECONDS.toNanos(90);
    /** To make a world is one long tick of the first game. */
    private static final long FIRST_STILL_AT_MOST = TimeUnit.MINUTES.toNanos(3);
    /** From when something has gone wrong until this stops waiting for the first game to say it. */
    private static final long TOLD_WITHIN = TimeUnit.SECONDS.toNanos(30);
    private static final int JOINS_WITHIN_TICKS = 20 * 90;
    /** To start and get in. The playtest has to give this much longer, or it would end before saying what was missing. */
    static final long COMES_WITHIN_TICKS = 20 * TimeUnit.NANOSECONDS.toSeconds(STARTS_WITHIN) + JOINS_WITHIN_TICKS;
    private static final int ANSWERS_WITHIN_SECONDS = 20;
    /** Ticks in the world before the first scene with them. */
    private static final int ARRIVED = 20;

    private final Playtest t;
    private final Path folder;
    private final long started = System.nanoTime();
    private final AtomicLong numbers = new AtomicLong();
    private final Map<Long, CompletableFuture<Object>> waiting = new ConcurrentHashMap<>();
    /** What went wrong there in something nobody waits for. */
    private final Queue<String> faults = new ConcurrentLinkedQueue<>();
    private Process game;
    private ServerSocket door;
    private volatile PairLine line;
    private volatile String where = "not started";
    /** 0 until the first one: a game that is loading says nothing for as long as it takes. */
    private volatile long lastPulse;
    private volatile long lastTick = started;
    private volatile String trouble;
    private volatile long troubled;
    private volatile boolean over;
    private int port;
    private int joining;
    private int inside;

    Pair(Playtest t, Path ours) {
        this.t = t;
        folder = ours.resolveSibling("playtest-pair-guest");
    }

    /** The second game takes as long to start as the first one did; meanwhile the world is made. */
    void start() throws IOException {
        String password = UUID.randomUUID().toString();
        door = new ServerSocket(0, 5, InetAddress.getLoopbackAddress());
        Files.createDirectories(folder);
        Path arguments = folder.resolve("arguments.txt");
        Files.write(arguments, command(door.getLocalPort()).stream()
                .map(a -> '"' + a.replace("\\", "\\\\").replace("\"", "\\\"") + '"').toList());
        ProcessBuilder builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "@" + arguments)
                .directory(folder.toFile()).redirectErrorStream(true).redirectOutput(log().toFile());
        builder.environment().put(PASSWORD, password);
        game = builder.start();
        LOGGER.info("PLAYTEST the second game is process {}", game.pid());
        inBackground("playtest-pair-door", () -> answerDoor(password));
        inBackground("playtest-pair-watch", this::watch);
    }

    /** As this game was started, with another name, in another folder and with the other role. */
    private static List<String> command(int line) {
        List<String> command = new ArrayList<>(ManagementFactory.getRuntimeMXBean().getInputArguments());
        command.removeIf(a -> a.startsWith("-Ddoomforge.playtest."));
        command.add("-Ddoomforge.playtest.pair=guest");
        command.add("-D" + LINE + "=" + line);
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));
        // The main class and the file with its arguments, whose path may have spaces.
        command.addAll(List.of(System.getProperty("sun.java.command").split(" ", 2)));
        command.addAll(List.of("--username", NAME));
        return command;
    }

    private Path log() {
        return folder.resolve("output.txt");
    }

    private static void inBackground(String name, Runnable job) {
        Thread thread = new Thread(job, name);
        thread.setDaemon(true);
        thread.start();
    }

    private void answerDoor(String password) {
        try (ServerSocket open = door) {
            while (line == null) {
                Socket caller = open.accept();
                if (new DataInputStream(caller.getInputStream()).readUTF().equals(password)) {
                    PairLine answered = new PairLine(caller);
                    where = "starting";
                    answered.listen(this::heard, e -> trouble("the line with the second game broke: " + e));
                    line = answered;
                } else {
                    caller.close();
                }
            }
        } catch (IOException e) {
            trouble("nobody can call: " + e);
        }
    }

    private void heard(Object message) {
        lastPulse = System.nanoTime();
        switch (message) {
            case PairLine.Pulse pulse -> where = pulse.where();
            case PairLine.Answered answered -> {
                CompletableFuture<Object> asked = waiting.remove(answered.number());
                if (asked != null && answered.failure() == null) {
                    asked.complete(answered.answer());
                } else if (asked != null) {
                    asked.completeExceptionally(new IllegalStateException("the second game: " + answered.failure()));
                }
            }
            default -> throw new IllegalStateException("unknown: " + message);
        }
    }

    private void watch() {
        while (!over) {
            long now = System.nanoTime();
            if (!game.isAlive()) {
                trouble("the second game closed by itself with " + game.exitValue());
            } else if (lastPulse == 0 && now - started > STARTS_WITHIN) {
                trouble("the second game never started");
            } else if (lastPulse != 0 && now - lastPulse > SILENT_AT_MOST) {
                trouble("the second game hangs");
            } else if (now - lastTick > FIRST_STILL_AT_MOST) {
                trouble("the first game hangs");
            }
            if (trouble != null && now - troubled > TOLD_WITHIN) {
                game.destroyForcibly();
                t.giveUp("both games keep going", trouble);
            }
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private synchronized void trouble(String what) {
        if (trouble == null && !over) {
            troubled = System.nanoTime();
            trouble = what + " (it was: " + where + "; see " + log() + ")";
            waiting.values().forEach(asked -> asked.completeExceptionally(new IllegalStateException(trouble)));
        }
    }

    /** Every tick of the first game. What it returns makes going on useless; null if all is well. */
    String tick() {
        lastTick = System.nanoTime();
        for (String fault = faults.poll(); fault != null; fault = faults.poll()) {
            t.check("the second game does it", false, fault);
        }
        return trouble;
    }

    /**
     * Whether the second player is in the world, alive and ready. If not, brings them in: to be asked every tick until
     * they are.
     */
    boolean ready() {
        if (lastPulse == 0) {
            return false; // Still loading.
        }
        if (port == 0) {
            open();
        }
        boolean here = where.equals(PairLine.IN_THE_WORLD) && t.other().in();
        inside = here ? inside + 1 : 0;
        if (inside >= ARRIVED) {
            joining = 0;
            return true;
        }
        if (!here) {
            if (joining > JOINS_WITHIN_TICKS) {
                trouble("the second player never got in");
            } else if (joining++ % 100 == 0) {
                int to = port;
                t.other().play(o -> o.join(to));
            }
        }
        return false;
    }

    /**
     * What "Open to LAN" does ({@code IntegratedServer.publishServer}), only for this computer and without announcing it:
     * it lets in whoever comes, with no account.
     */
    private void open() {
        IntegratedServer server = t.mc.getSingleplayerServer();
        server.setUsesAuthentication(false);
        server.setFlightAllowed(false); // Or nobody would ever be thrown out for floating, as on most servers.
        port = HttpUtil.getAvailablePort();
        try {
            server.getConnection().startTcpServerListener(InetAddress.getLoopbackAddress(), port);
            var published = IntegratedServer.class.getDeclaredField("publishedPort");
            published.setAccessible(true);
            published.setInt(server, port); // A menu no longer stops the world.
        } catch (IOException | ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** At their next tick. */
    <R> CompletableFuture<R> ask(PairLine.Question<R> question) {
        long number = numbers.incrementAndGet();
        CompletableFuture<Object> answer = new CompletableFuture<>();
        waiting.put(number, answer);
        try {
            line.say(new PairLine.Asked(number, question));
        } catch (IOException e) {
            waiting.remove(number);
            throw new IllegalStateException("It could not be told to the second game", e);
        }
        if (trouble != null) {
            answer.completeExceptionally(new IllegalStateException(trouble));
        }
        @SuppressWarnings("unchecked")
        CompletableFuture<R> typed = (CompletableFuture<R>) answer;
        return typed;
    }

    void play(PairLine.Step step) {
        ask(theirs -> {
            step.play(theirs);
            return null;
        }).exceptionally(e -> {
            if (trouble == null) {
                faults.add(e.getMessage());
            }
            return null;
        });
    }

    <R> R answer(PairLine.Question<R> question) {
        try {
            return ask(question).get(ANSWERS_WITHIN_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IllegalStateException("No answer from the second game", e);
        }
    }

    /** Nothing more to play. */
    void end() {
        over = true;
        if (game != null) {
            game.destroyForcibly();
        }
    }
}
