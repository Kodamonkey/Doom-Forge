package dev.doomforge.saga;

import dev.doomforge.saga.core.Act;
import dev.doomforge.saga.core.OpenAct;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * What a player has thrown and is still flying: one act, told when it is gone, however many it goes through. Turned back by
 * somebody, what it does from then on is not of whoever threw it.
 */
public final class ThrownAct {
    private final OpenAct act = new OpenAct();
    @Nullable
    private UUID thrower;

    public void begins(@Nullable Entity owner, Act.Kind kind) {
        if (owner instanceof ServerPlayer player) {
            thrower = player.getUUID();
            act.begin(kind, player.level().getGameTime(), false);
        }
    }

    /** @param owner whose it is now */
    public void reaches(@Nullable Entity owner, Entity target) {
        if (owner instanceof ServerPlayer player && player.getUUID().equals(thrower)) {
            Doing.reach(player, act, target);
        }
    }

    public void over(Level level) {
        Act done = act.end();
        if (done != null && level instanceof ServerLevel server
                && server.getServer().getPlayerList().getPlayer(thrower) instanceof ServerPlayer player) {
            Acts.on(player, done);
        }
    }
}
