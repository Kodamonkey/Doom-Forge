package dev.doomforge.combat;

import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import net.minecraft.world.entity.player.Player;

/** What a press of the guard does, the same on both sides. */
public final class GuardPress {
    private GuardPress() {
    }

    /**
     * It cuts the hit in progress and may parry from now. With the new core it also gives up the protection of a dash.
     *
     * @param now  by the clock of the combo on this side
     * @param made when it was made, by the same clock. Only the new core tells it from now
     */
    public static void apply(Player player, CombatData data, long now, long made) {
        boolean server = !player.level().isClientSide();
        if (ServerConfig.newCore()) {
            data.combo.cutByGuard(now);
            data.guard.pressPerfect(now, made, GuardConfig.guard(), server);
            MobilityAttachments.state(player).endIFrames(player.level().getGameTime());
        } else {
            data.combo.giveWay();
            data.guard.press(now, GuardConfig.guard(), server);
        }
    }

    /** Every tick: a press made while the guard was broken counts once it no longer is. */
    public static void tick(Player player, CombatData data, long now) {
        if (ServerConfig.newCore()) {
            data.guard.opensKept(now, GuardConfig.guard(), !player.level().isClientSide());
        }
    }
}
