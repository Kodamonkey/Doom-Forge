package dev.doomforge.sorcery.server;

import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorcerySounds;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.SorceryTuning;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The Arcane Edge on the server: how long the blade stays lit and what that adds to its blows. */
public final class ServerEdge {
    private ServerEdge() {
    }

    /** The essence is already paid. The caller syncs the state. */
    static void light(ServerPlayer player, SorceryState state, SorceryTuning tuning) {
        state.lightEdge(tuning);
        player.setData(SorceryAttachments.EDGE, true);
        play(player, player, SorcerySounds.EDGE_LIGHT); // The caster already heard it from its own client.
    }

    /** Whatever the reason. Nothing happens if it is not lit. */
    public static void putOut(ServerPlayer player) {
        if (!SorceryAttachments.edgeLit(player)) {
            return;
        }
        SorceryAttachments.state(player).putOutEdge();
        player.setData(SorceryAttachments.EDGE, false);
        player.syncData(SorceryAttachments.STATE);
        play(player, null, SorcerySounds.EDGE_OUT);
    }

    /** Every tick, after the state's own. */
    public static void tick(ServerPlayer player, SorceryState state) {
        if (SorceryAttachments.edgeLit(player)
                && (!state.edgeActive() || !player.isAlive() || !ServerConfig.sorcery().enabled())) {
            putOut(player);
        }
    }

    /** Whether a blow now carries the light. It waits, and time goes on, while there is no blade in the hand. */
    public static boolean strikes(ServerPlayer player) {
        return SorceryAttachments.state(player).edgeActive() && CombatWeapons.isComboWeapon(player.getMainHandItem());
    }

    /** Damage that each blow of the weapon in hand gets from the light. */
    public static float bonus(ServerPlayer player) {
        return strikes(player) ? ServerConfig.sorcery().edge().bonusDamage() : 0;
    }

    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        putOutIfServer(event);
    }

    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        putOutIfServer(event);
    }

    private static void putOutIfServer(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            putOut(player);
        }
    }

    private static void play(ServerPlayer player, Player except, SorcerySounds.Cue cue) {
        player.level().playSound(except, player.getX(), player.getY(0.6), player.getZ(), cue.sound(),
                player.getSoundSource(), cue.volume(), cue.pitch());
    }
}
