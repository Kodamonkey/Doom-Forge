package dev.doomforge.mobility.client;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.client.ClientCombat;
import dev.doomforge.combat.client.ClientForms;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.RollSounds;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Landing;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.Tumble;
import dev.doomforge.mobility.core.Tumble.Kind;
import dev.doomforge.mobility.net.LandingRollPayload;
import dev.doomforge.stamina.Stamina;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** With the new core: the local player's roll out of a fall. {@link ClientRoll} reads its key and carries it. */
final class ClientTumble {
    /** Where the keys pointed when it was asked for. */
    private static Dir dir = Dir.ZERO;

    private ClientTumble() {
    }

    static void reset() {
        dir = Dir.ZERO;
    }

    static Dir dir() {
        return dir;
    }

    static void ask(LocalPlayer player, Dir wish) {
        if (MobilityAttachments.state(player).tumble().press(AnimClock.ticks())) {
            dir = wish;
        }
    }

    /** Before the player moves in this tick. */
    static void tell(LocalPlayer player) {
        if (asked(player)) {
            int ago = MobilityAttachments.state(player).tumble().ago(AnimClock.ticks());
            PacketDistributor.sendToServer(new LandingRollPayload(ago, (float) dir.x(), (float) dir.z()));
        }
    }

    /** In the air, with a press that would still be worth something. */
    static boolean asked(LocalPlayer player) {
        return MobilityAttachments.state(player).tumble().ago(AnimClock.ticks()) >= 0 && !FactsReader.groundedForTick(player);
    }

    /** The player touches the ground. True if that is a roll and not a hard landing. */
    static boolean lands(LocalPlayer player, float distance, float multiplier) {
        MobilityState state = MobilityAttachments.state(player);
        long now = AnimClock.ticks();
        Kind kind = ServerConfig.newCore() && !state.plunging() && Landing.isHard(distance, multiplier)
                ? state.tumble().at(now) : Kind.NONE;
        if (kind == Kind.NONE) {
            return false;
        }
        CombatData data = CombatAttachments.data(player);
        state.tumble().used();
        state.tumbled(player.level().getGameTime(), kind == Kind.PERFECT);
        ClientCombat.aboutToCut(data, now);
        ClientForms.cut(player);
        data.feet.tumbles(now, 0, data.combo);
        if (kind == Kind.PERFECT) {
            Stamina.state(player).restore(Tumble.STAMINA, Stamina.tuning(player));
        }
        ClientMobility.halt();
        ClientRoll.carry(player, dir);
        RollSounds.play(player);
        MobilityGestures.roll(player, dir);
        return true;
    }
}
