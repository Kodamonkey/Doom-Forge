package dev.doomforge.playtest;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.client.MobilityKeys;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What the second player of {@code runPlaytestPair} is for: somebody else is there and is seen, dies and comes back,
 * what they do takes a while to arrive, and Minecraft throws out whoever floats. Every other scene with
 * two players counts on these.
 */
final class PairScenes {
    private static final int PROBES = 20;
    /** Beyond the delay: what the computer takes, and the clock of Windows. */
    private static final long SLACK_MILLIS = 40;
    /** Minecraft counts the ticks in the air and throws out at the next one after these. */
    private static final int FLOATS_AT_MOST = 80;
    /** Ticks each way. */
    private static final int FAR = 4;

    private final Playtest t;
    private Vec3 from;
    /** The most ticks that the server has counted the second player in the air. */
    private int floated;

    PairScenes(Playtest t) {
        this.t = t;
    }

    List<Scene> all() {
        List<Scene> scenes = List.of(join(), death(), afterDeath(), floating(), floatingAsInLan(), delay(0), delay(1), delay(2),
                delay(FAR));
        scenes.forEach(s -> s.tags("pair"));
        return Scene.tagged("red", "c1", scenes);
    }

    private Scene join() {
        return new Scene("pair-join").at(-9, () -> {
            t.give(0, new ItemStack(Items.IRON_SWORD));
            t.other().server(p -> {
                p.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
                return null;
            });
            // Face to face: they stand to our left.
            t.holdLook = false;
            t.player().setYRot(-90);
            t.other().play(o -> {
                o.holdLook = false;
                o.player().setYRot(90);
            });
        }).at(0, () -> {
            AbstractClientPlayer seen = t.other().seen();
            t.check("we see them", seen instanceof RemotePlayer, seen);
            String theirs = t.other().ask(o -> o.mc.level.players().stream()
                    .map(p -> p.getGameProfile().getName() + (p == o.mc.player ? " here" : " there")).sorted().toList().toString());
            t.check("they see us", theirs.equals("[Dev there, Second here]"), theirs);
            boolean alone = t.other().ask(o -> o.mc.getSingleplayerServer() == null);
            t.check("their game has no server of its own", alone, alone);
            boolean account = t.other().server(p -> p.server.usesAuthentication() || p.server.isFlightAllowed());
            t.check("nobody asks for an account and nobody may float", !account, account);
        }).at(4, () -> {
            t.shot("t04");
            t.other().shot("t04");
        }).at(8, () -> t.other().play(o -> o.tap(o.mc.options.keyAttack))).shots(t, 10, 12, 14).at(12, () -> t.other().shot("t12"))
                .at(40, () -> {
                    from = t.other().seen().position();
                    t.other().play(o -> {
                        o.player().setYRot(0);
                        o.press(o.mc.options.keyUp);
                    });
                }).at(60, () -> {
                    t.other().play(o -> o.release(o.mc.options.keyUp));
                    t.player().setYRot(-35); // Towards where they are going.
                }).at(75, () -> {
                    double ahead = t.other().seen().getZ() - from.z;
                    t.check("we see them walk", ahead > 2.5, ahead);
                    agree();
                    boolean set = t.other().ask(o -> {
                        ArenaSettings.newCore(true);
                        boolean on = ServerConfig.newCore();
                        ArenaSettings.standard();
                        return on && !ServerConfig.newCore();
                    });
                    t.check("the settings of their game can be moved", set, set);
                }).shots(t, 75).at(78, () -> { });
    }

    /** The three games of it: theirs, the server and ours. */
    private void agree() {
        double[] own = t.other().ask(o -> new double[] {o.player().getX(), o.player().getY(), o.player().getZ()});
        Vec3 theirs = new Vec3(own[0], own[1], own[2]);
        Vec3 server = t.other().server(p -> p.position());
        Vec3 ours = t.other().seen().position();
        t.check("all agree on where they are", theirs.distanceTo(server) < 0.05 && theirs.distanceTo(ours) < 0.05,
                theirs + ", server " + server + ", seen by us " + ours);
    }

    /** Both die. The next scene has to find them back, each in their own place. */
    private Scene death() {
        return new Scene("pair-death").at(-2, () -> t.other().mayLeave()).at(0, () -> {
            t.server(PairScenes::kill);
            t.other().server(PairScenes::kill);
        }).at(20, () -> {
            t.check("the second player is dead", !t.other().in(), t.other().server(p -> p.getHealth()));
            String screen = t.other().ask(o -> o.mc.screen == null ? "none" : o.mc.screen.getClass().getSimpleName());
            t.check("and their game says so", screen.equals("DeathScreen"), screen);
        });
    }

    private static Void kill(ServerPlayer player) {
        player.kill();
        return null;
    }

    private Scene afterDeath() {
        return new Scene("pair-death-after").at(0, () -> {
            String own = t.server(p -> p.getGameProfile().getName() + " " + p.getHealth());
            t.check("the first player is still the first", own.equals("Dev 20.0"), own);
            String theirs = t.other().ask(o -> o.player().getGameProfile().getName() + " " + o.player().getHealth() + " "
                    + (o.mc.screen == null));
            t.check("the second one is back", theirs.equals("Second 20.0 true"), theirs);
            double apart = t.other().seen().getX() - t.player().getX();
            t.check("each in their place", Math.abs(apart - Other.LEFT) < 0.05, apart);
            t.orbit(140, 10, 6);
            t.other().play(o -> o.press(o.mc.options.keyUp));
        }).shots(t, 6).at(20, () -> {
            t.other().play(o -> o.release(o.mc.options.keyUp));
            t.check("they can walk", t.other().seen().getZ() - t.z > 2, t.other().seen().getZ() - t.z);
        }).at(30, this::agree);
    }

    /** Still in the air with nothing below. Their game does it alone: the server knows of no reason for it. */
    private void hang() {
        floated = 0;
        t.other().play(o -> {
            o.player().setNoGravity(true);
            o.player().setDeltaMovement(Vec3.ZERO);
        });
        t.other().server(p -> {
            p.teleportTo(p.serverLevel(), t.x + Other.LEFT, t.y + 5, t.z, 0, 0);
            return null;
        });
    }

    private void count() {
        floated = Math.max(floated, t.other().server(p -> p == null ? 0 : p.connection.aboveGroundTickCount));
    }

    private Scene floating() {
        int[] first = new int[1];
        return new Scene("pair-float").at(-9, () -> {
            t.other().mayLeave();
            t.film(new Vec3(t.x + Other.LEFT, t.y + 3, t.z + 9), new Vec3(t.x + Other.LEFT, t.y + 3, t.z));
        }).at(0, this::hang).during(1, 60, this::count).shots(t, 40).at(60, () -> {
            first[0] = floated;
            t.check("a while in the air is allowed", floated > 40 && t.other().in(), floated);
            t.other().play(o -> o.player().setNoGravity(false));
        }).at(90, () -> {
            int now = t.other().server(p -> p.connection.aboveGroundTickCount);
            t.check("landing forgives it", now == 0 && t.other().in(), now);
            t.delay(FAR); // They still have to read why.
        }).at(95, this::hang).during(96, 220, () -> {
            if (t.other().in()) {
                count();
            }
        }).at(221, () -> {
            boolean in = t.other().in();
            t.check("the server throws out whoever floats", !in, in ? "still in after " + floated : "out");
            // The farewell takes FAR ticks to leave, and until then the server goes on counting.
            t.check("after 80 ticks", floated > FLOATS_AT_MOST && floated <= FLOATS_AT_MOST + 1 + FAR + 2,
                    floated + ", before landing " + first[0]);
            String reason = t.other().thrownOutFor();
            t.check("and they read why", reason.equals("multiplayer.disconnect.flying"), reason);
            t.check("the first player stays", t.player().isAlive() && t.other().seen() == null, t.other().seen());
            t.other().shot("out");
        }).at(226, () -> { });
    }

    /** What a world opened to the local network does by itself: with it no scene would ever see anybody thrown out. */
    private Scene floatingAsInLan() {
        return new Scene("pair-float-lan").at(-2, () -> allowFlight(true)).at(0, this::hang).during(1, 120, this::count)
                .at(120, () -> {
                    t.check("with flight allowed nobody is thrown out", t.other().in() && floated == 0, floated);
                    t.other().play(o -> o.player().setNoGravity(false));
                }).at(150, () -> allowFlight(false)).at(155, () -> { });
    }

    private void allowFlight(boolean allowed) {
        t.server(p -> {
            p.server.setFlightAllowed(allowed);
            return null;
        });
    }

    /** Each way by itself, and then a dash from afar, which both sides must end in the same place. */
    private Scene delay(int ticks) {
        return new Scene("pair-delay-" + ticks).at(-5, () -> t.delay(ticks)).at(0, () -> {
            PairProbe.took();
            t.other().ask(o -> PairProbe.took());
        }).during(1, PROBES, () -> {
            t.other().play(o -> PacketDistributor.sendToServer(PairProbe.now()));
            t.other().server(p -> {
                PacketDistributor.sendToPlayer(p, PairProbe.now());
                return null;
            });
        }).at(PROBES + 15, () -> {
            late("what they do arrives late", ticks, PairProbe.took());
            late("what they are told, too", ticks, t.other().ask(o -> PairProbe.took()));
            from = t.other().server(p -> p.position());
            t.orbit(140, 10, 6);
            t.other().play(o -> o.press(o.mc.options.keyUp));
            t.other().play(o -> o.tap(MobilityKeys.DASH));
        }).at(PROBES + 18, () -> t.other().play(o -> o.release(o.mc.options.keyUp)))
                .shots(t, PROBES + 16, PROBES + 18, PROBES + 20, PROBES + 22, PROBES + 24, PROBES + 26).at(PROBES + 50, () -> {
                    double gone = t.other().server(p -> p.position()).subtract(from).horizontalDistance();
                    t.check("their dash works", gone > 2.5, gone);
                    agree();
                }).at(PROBES + 52, () -> { });
    }

    private void late(String what, int ticks, long[] took) {
        long wanted = ticks * 50L;
        // The middle one: a computer that stalls spoils the slowest.
        long middle = took.length == 0 ? -1 : took[took.length / 2];
        t.check(what, took.length == PROBES && took[0] >= wanted - 2 && middle <= wanted + SLACK_MILLIS,
                "wanted " + wanted + " ms, middle " + middle + ", all " + Arrays.toString(took));
    }
}
