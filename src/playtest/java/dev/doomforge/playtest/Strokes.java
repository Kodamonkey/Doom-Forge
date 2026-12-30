package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.ComboState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Every strike that a player makes, also one that takes the place of another, and in how many ticks each lands. In the
 * game of whoever strikes, and in the server for each of the players.
 */
final class Strokes {
    private static final Strokes HERE = new Strokes(null);
    private static final List<Strokes> THERE = Collections.synchronizedList(new ArrayList<>());
    private static boolean listens;

    private final String who;
    private final List<String> seen = Collections.synchronizedList(new ArrayList<>());
    private String last = "";
    private String landed = "";

    private Strokes(String who) {
        this.who = who;
    }

    /** In this game, from now on. */
    static void here() {
        listen();
        HERE.seen.clear();
    }

    /** In the server, from now on. */
    static void there(ServerPlayer player) {
        listen();
        THERE.removeIf(s -> s.who.equals(player.getGameProfile().getName()));
        THERE.add(new Strokes(player.getGameProfile().getName()));
    }

    /** "ANSWER, ANSWER lands in 2". */
    static String ofHere() {
        return String.join(", ", HERE.seen);
    }

    static String ofThere(ServerPlayer player) {
        return THERE.stream().filter(s -> s.who.equals(player.getGameProfile().getName())).findFirst()
                .map(s -> String.join(", ", s.seen)).orElse("");
    }

    private static void listen() {
        if (listens) {
            return;
        }
        listens = true;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ClientTickEvent.Post event) -> {
            if (Minecraft.getInstance().player != null) {
                HERE.look(Minecraft.getInstance().player, AnimClock.ticks());
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                List.copyOf(THERE).stream().filter(s -> s.who.equals(player.getGameProfile().getName()))
                        .forEach(s -> s.look(player, player.level().getGameTime()));
            }
        });
    }

    private void look(Player player, long now) {
        ComboState combo = CombatAttachments.data(player).combo;
        if (!combo.active()) {
            return;
        }
        String strike = combo.move() + " " + combo.hitStart();
        if (!strike.equals(last)) {
            last = strike;
            seen.add(combo.move().name());
        }
        if (combo.landed() && !landed.equals(strike)) {
            landed = strike;
            seen.add(combo.move() + " lands in " + (now - combo.hitStart()));
        }
    }
}
