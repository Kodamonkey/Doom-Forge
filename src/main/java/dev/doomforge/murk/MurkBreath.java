package dev.doomforge.murk;

import dev.doomforge.DoomForge;
import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.core.BreathState;
import dev.doomforge.murk.core.BreathTuning;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The breath of each player: the fog takes it, and once it is gone, it wounds. */
public final class MurkBreath {
    /** Ticks between syncs while it is not full. The client goes on by itself in between. */
    private static final int SYNC_INTERVAL_TICKS = 40;

    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "murk"));

    private MurkBreath() {
    }

    /** Whether the fog is taking this player's breath now. The same on both sides. */
    public static boolean isLosing(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator()
                && Murk.inside(player.level(), player.getEyePosition());
    }

    /** Runs on both logical sides. */
    static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        // On a client only the local player's is synced.
        if (player.level().isClientSide() && !player.isLocalPlayer()) {
            return;
        }
        BreathTuning tuning = Murk.breath(player.level());
        BreathState breath = MurkAttachments.breath(player);
        boolean wasFull = breath.isFull(tuning);
        boolean losing = isLosing(player);
        if (player instanceof ServerPlayer serverPlayer) {
            HeldBreath.check(serverPlayer);
        }
        boolean held = breath.holding();
        if (wasFull && !losing && !held) {
            return;
        }
        boolean wounds = breath.tick(losing, tuning);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (wasFull || breath.isFull(tuning) || held != breath.holding() || player.tickCount % SYNC_INTERVAL_TICKS == 0) {
            serverPlayer.syncData(MurkAttachments.BREATH);
        }
        if (wounds && MurkConfig.damagePerSecond() > 0) {
            player.hurt(player.level().damageSources().source(DAMAGE), MurkConfig.damagePerSecond());
        }
    }
}
