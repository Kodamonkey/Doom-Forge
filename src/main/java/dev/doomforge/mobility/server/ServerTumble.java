package dev.doomforge.mobility.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.server.ServerForms;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.RollSounds;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.Heading;
import dev.doomforge.mobility.core.Landing;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.Tumble;
import dev.doomforge.mobility.core.Tumble.Kind;
import dev.doomforge.mobility.net.LandingRollPayload;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.core.Act;
import dev.doomforge.stamina.Stamina;
import net.minecraft.server.level.ServerPlayer;

/** Server side of the roll out of a fall, with the new core. */
public final class ServerTumble {
    private ServerTumble() {
    }

    /** Network entry point. */
    public static void onTold(ServerPlayer player, LandingRollPayload payload) {
        if (ServerConfig.newCore() && MobilityAttachments.state(player).tumble()
                .told(player.level().getGameTime(), payload.ago(), ServerConfig.tuning().serverTimingSlack())) {
            MobilityAttachments.landing(player).roll = DashMath.sanitize(payload.dirX(), payload.dirZ());
        }
    }

    /** The player touches the ground. What it makes of the fall, which is then no hard landing. */
    public static Kind land(ServerPlayer player, float distance, float multiplier) {
        MobilityState state = MobilityAttachments.state(player);
        long now = player.level().getGameTime();
        Kind kind = ServerConfig.newCore() && Landing.isHard(distance, multiplier) ? state.tumble().at(now) : Kind.NONE;
        if (kind == Kind.NONE) {
            return kind;
        }
        CombatData data = CombatAttachments.data(player);
        state.tumble().used();
        Doing.tell(player, Act.Kind.LAND, null, true);
        state.tumbled(now, kind == Kind.PERFECT);
        ServerForms.cutShort(player);
        data.feet.tumbles(now, ServerConfig.tuning().serverTimingSlack(), data.combo);
        if (kind == Kind.PERFECT) {
            Stamina.restore(player, Tumble.STAMINA);
            data.streak.keep(now);
        }
        AnimNetwork.show(player, MobilityClips.roll(Heading.of(player.getYRot(), MobilityAttachments.landing(player).roll)), false);
        RollSounds.play(player);
        return kind;
    }
}
