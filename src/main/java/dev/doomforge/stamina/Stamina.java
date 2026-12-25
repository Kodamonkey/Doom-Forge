package dev.doomforge.stamina;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.DoomForge;
import dev.doomforge.config.ProgressConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.stamina.core.StaminaState;
import dev.doomforge.stamina.core.StaminaTuning;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The players' stamina. Saved, sent to its owner only, and not copied on death, so a respawned player
 * starts full. The server is the authority; the client advances its own copy the same way so the bar
 * moves smoothly.
 *
 * <p>Sync replaces the client's object on every packet: never keep a {@link StaminaState} between ticks,
 * always re-read it through {@link #state(Player)}.
 */
public final class Stamina {
    /** Ticks between periodic syncs while it is not full. */
    private static final int SYNC_INTERVAL_TICKS = 20;

    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    /** Lenient and optional: decoding never fails. */
    private static final Codec<StaminaState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.lenientOptionalFieldOf("amount", StaminaTuning.defaults().max()).forGetter(StaminaState::amount),
            Codec.INT.lenientOptionalFieldOf("regen_delay", 0).forGetter(StaminaState::regenDelay)
    ).apply(instance, StaminaState::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, StaminaState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, StaminaState::amount,
            ByteBufCodecs.VAR_INT, StaminaState::regenDelay,
            StaminaState::new);

    public static final Supplier<AttachmentType<StaminaState>> STATE = REGISTRY.register("stamina",
            () -> AttachmentType.builder(holder -> StaminaState.full(
                            holder instanceof Player player ? tuning(player) : ServerConfig.stamina()))
                    .serialize(CODEC)
                    .sync((holder, to) -> holder == to, STREAM_CODEC)
                    .build());

    private Stamina() {
    }

    public static StaminaState state(Player player) {
        return player.getData(STATE);
    }

    /** One player's numbers: the server's config plus what they learnt. The only way to read them for a player. */
    public static StaminaTuning tuning(Player player) {
        StaminaTuning base = ServerConfig.stamina();
        return !Abilities.has(player, Ability.LONG_BREATH) ? base : new StaminaTuning(
                base.max() + ProgressConfig.longBreathStamina(), base.regenDelayTicks(), base.regenPerSecond());
    }

    /** Pays and tells the owner at once, or returns false if it is not enough. */
    public static boolean spend(ServerPlayer player, float cost) {
        if (!state(player).spend(cost, tuning(player))) {
            return false;
        }
        sync(player);
        return true;
    }

    public static void sync(ServerPlayer player) {
        player.syncData(STATE);
    }

    /** Runs on both logical sides. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        // On a client only the local player's is synced; other players' copies are never read.
        if (player.level().isClientSide() && !player.isLocalPlayer()) {
            return;
        }
        StaminaTuning tuning = tuning(player);
        StaminaState state = state(player);
        boolean wasFull = state.amount() >= tuning.max();
        state.clampTo(tuning);
        state.tick(tuning);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        boolean full = state.amount() >= tuning.max();
        // One last sync when it fills up, so the client ends exactly at the server's value.
        if ((!full && player.tickCount % SYNC_INTERVAL_TICKS == 0) || (full && !wasFull)
                || player.tickCount == SYNC_INTERVAL_TICKS) {
            sync(serverPlayer);
        }
    }
}
