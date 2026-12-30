package dev.doomforge.playtest;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/**
 * The second player, as the scenes see them. Every scene marked {@code pair} starts with them whole and with empty hands,
 * {@link #LEFT} blocks to the left of the first one and looking the same way.
 *
 * <p>What they do in their own game goes in {@link #play} and {@link #ask}, with the same words the scenes use for the
 * first player: {@code t.other().play(o -> o.press(o.mc.options.keyUp))}. It happens at their next tick, and they have
 * their own clock: do not count on an exact tick between the two games.
 *
 * <p>Minecraft sends the settings of the server only when somebody joins. A scene that moves one moves it in both:
 * {@code ArenaSettings.newCore(true)} and {@code t.other().play(o -> ArenaSettings.newCore(true))}.
 */
final class Other {
    static final double LEFT = 3;

    private final Playtest t;
    private final Pair pair;
    /** Their pictures by scene, to be put on its sheet. */
    private final Map<String, List<Path>> shots = new LinkedHashMap<>();
    private boolean mayLeave;

    Other(Playtest t, Pair pair) {
        this.t = t;
        this.pair = pair;
    }

    /** In their game, without waiting. If it cannot be done it is a failed check. */
    void play(PairLine.Step step) {
        pair.play(step);
    }

    /** In their game, waiting for the answer: this game stands still for a tick or so, and its server with it. */
    <R> R ask(PairLine.Question<R> question) {
        return pair.answer(question);
    }

    /** On the server, which is that of the first game. */
    <T> T server(Function<ServerPlayer, T> job) {
        return t.server(p -> job.apply(p.server.getPlayerList().getPlayerByName(Pair.NAME)));
    }

    /** The server has them in and alive. */
    boolean in() {
        return server(p -> p != null && !p.isDeadOrDying() && !p.hasDisconnected());
    }

    /** How the first player's game sees them; null if it does not. */
    AbstractClientPlayer seen() {
        return t.mc.level.players().stream().filter(p -> p.getGameProfile().getName().equals(Pair.NAME)).findFirst().orElse(null);
    }

    /** A picture of what they see. It goes on the sheet of the scene, after those of the first player. */
    void shot(String name) {
        Path file = t.picture("other-" + name);
        shots.computeIfAbsent(t.scene(), s -> new ArrayList<>()).add(file);
        String path = file.toString();
        play(o -> o.shotTo(path));
    }

    /**
     * In this scene they may be thrown out or die; the next one finds them back. In any other it is a failed check,
     * whatever the scene is about.
     */
    void mayLeave() {
        mayLeave = true;
    }

    /** Why they are not in, as Minecraft names it: "multiplayer.disconnect.flying". Empty if nobody told them. */
    String thrownOutFor() {
        return ask(Playtest::thrownOutFor);
    }

    void reset(double x, double y, double z) {
        mayLeave = false;
        t.delay(0);
        play(o -> {
            o.ownReset();
            Playtest.ownAsNew(o.player());
        });
        server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            Playtest.asNew(p);
            Playtest.canBeHurt(p);
            p.setRespawnPosition(p.server.overworld().dimension(), null, 0, false, false);
            p.teleportTo(p.server.overworld(), x + LEFT, y, z, 0, 0);
            return null;
        });
    }

    /** At the end of a scene. */
    void stillIn() {
        if (!mayLeave) {
            boolean in = in();
            t.check("the second player is still in", in, in ? "in" : thrownOutFor());
        }
    }

    Map<String, List<Path>> shots() {
        return shots;
    }
}
