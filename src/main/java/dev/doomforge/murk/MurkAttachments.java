package dev.doomforge.murk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.DoomForge;
import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.core.BreathState;
import dev.doomforge.murk.core.BreathTuning;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What hangs from levels and players for the fog. */
public final class MurkAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    /**
     * On every level of each side, so that both ask the same way. Not saved: the server makes it from
     * {@link MurkData}, a client from what it is sent.
     */
    public static final Supplier<AttachmentType<MurkView>> VIEW =
            REGISTRY.register("murk_view", () -> AttachmentType.builder(() -> MurkView.NONE).build());

    /** Lenient and optional: decoding never fails. */
    private static final Codec<BreathState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.lenientOptionalFieldOf("left", (float) BreathTuning.defaults().maxTicks())
                    .forGetter(BreathState::left),
            Codec.INT.lenientOptionalFieldOf("choking", 0).forGetter(BreathState::choking)
    ).apply(instance, BreathState::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, BreathState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, BreathState::left, ByteBufCodecs.VAR_INT, BreathState::choking,
            ByteBufCodecs.BOOL, BreathState::holding, BreathState::new);

    /**
     * Saved, so that leaving the game does not refill it; whether they hold it is not. Not copied on death: a respawned
     * player starts full.
     */
    public static final Supplier<AttachmentType<BreathState>> BREATH = REGISTRY.register("murk_breath",
            () -> AttachmentType.builder(() -> BreathState.full(MurkConfig.breath()))
                    .serialize(CODEC)
                    .sync((holder, to) -> holder == to, STREAM_CODEC)
                    .build());

    /** Server only: when they last blew. */
    static final Supplier<AttachmentType<Long>> BLOWN =
            REGISTRY.register("breath_blown", () -> AttachmentType.builder(() -> 0L).build());

    private MurkAttachments() {
    }

    /** Never keep it between ticks: each sync puts another object in its place. */
    public static BreathState breath(Player player) {
        return player.getData(BREATH);
    }
}
