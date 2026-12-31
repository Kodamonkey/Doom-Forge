package dev.doomforge.combat.client;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatData.Silent;
import dev.doomforge.combat.Forms;
import dev.doomforge.combat.Silence;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ImpactKind;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.SilentStrike.Way;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.net.SilentKillPayload;
import dev.doomforge.foe.client.SenseCues;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.mobility.client.ClientMobility;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.stamina.Stamina;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;

/** The silent strike of the local player: whom a click takes, how it carries them there and the next one. */
public final class ClientSilence {
    /** Whoever a click kills now, by entity number. */
    private static int marked = Silence.NOBODY;

    private ClientSilence() {
    }

    /** Whether the eyelid over this one is white: a click kills it in silence. */
    public static boolean marks(LivingEntity e) {
        return e.getId() == marked;
    }

    /** At the start of each tick, and with the world. */
    static void forget() {
        marked = Silence.NOBODY;
    }

    /** Tells whoever chooses the strike of a press, new or kept, that it may be a silent one. */
    static void read(LocalPlayer player, CombatData data, StrikeChoice.Facts facts, MoveTable table, boolean pressed, long now) {
        data.nextSilent = null;
        data.combo.reachesIn(0);
        if (!Silence.works(player)) {
            return;
        }
        boolean trail = data.trail.open(now, 0);
        LivingEntity aimed = Silence.aimed(player, data, ClientCombat::isRival, ClientSilence::unaware, trail, now);
        LivingEntity dies = data.combo.active() && data.combo.move() == Move.SILENT && data.silent != null
                ? Forms.living(player.level(), data.silent.foe()) : aimed;
        marked = dies != null && Silence.kills(dies) ? dies.getId() : Silence.NOBODY;
        // One that is kept is still for whoever the server was told.
        boolean kept = data.combo.buffered() && (data.combo.active() || !pressed);
        LivingEntity foe = kept ? Forms.living(player.level(), data.silentAsked) : aimed;
        Way way = foe == null || !unaware(foe) ? null : Silence.way(player, data, foe, false, trail, 0, now);
        if (way != null && table.moves().contains(Move.SILENT)) {
            data.nextSilent = new Silent(ComboState.NO_PRESS, foe.getId(), way, Silence.ticks(player, foe, way));
            data.combo.reachesIn(data.nextSilent.ticks());
            facts.unawareAt = 0;
            facts.moves.add(Move.SILENT);
        }
    }

    private static boolean unaware(LivingEntity e) {
        return SenseCues.step(e) < Awareness.STEP_FIGHT && !SenseCues.spent(e);
    }

    /** What the server is told of whom a press of this strike is for. */
    static int asks(CombatData data, Move move) {
        data.silentAsked = move == Move.SILENT && data.nextSilent != null ? data.nextSilent.foe() : Silence.NOBODY;
        return data.silentAsked;
    }

    /** One begins. Before its gesture is chosen. */
    static void starts(CombatData data) {
        data.silent = data.nextSilent;
    }

    /** It carries the player. After the feet know of it. */
    static void moves(LocalPlayer player, CombatData data, long now) {
        if (data.silent == null || !(player.level().getEntity(data.silent.foe()) instanceof LivingEntity foe)) {
            return;
        }
        Way way = data.silent.way();
        if (way == Way.TRAIL) {
            data.trail.flies(now);
            Stamina.state(player).spend(Silence.cost(player, way), Stamina.tuning(player));
        }
        if (way == Way.BEHIND) {
            ClientMobility.lungeAt(player, foe, data.combo.spec().push());
        } else if (way.flies()) {
            if (data.feet.stance(now) == Stance.LEDGE) {
                data.feet.endStance();
            }
            ClientMobility.flyTo(player, foe, data.combo.spec().windup());
        }
    }

    /** The contact, as it is felt. What comes of it is up to the server. */
    static void touch(LocalPlayer player, CombatData data) {
        if (data.silent != null && Forms.living(player.level(), data.silent.foe()) instanceof LivingEntity foe
                && Silence.reaches(player, foe, 0) && data.combo.strikes(foe.getId())) {
            Impact.landed(ImpactKind.LIGHT, foe);
            data.feet.hit();
        }
    }

    /** Network handler. Runs on the main thread, on a client only. */
    public static void onKill(SilentKillPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            CombatAttachments.data(player).trail.told(payload.death(), AnimClock.ticks());
        }
    }
}
