package dev.doomforge.mobility;

import dev.doomforge.DoomForge;
import dev.doomforge.mobility.core.MobilityState;
import java.util.function.Supplier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-player mobility data. No attachment is serialized or copied on death: state starts
 * clean on every player object, including after respawn and returning from the End.
 */
public final class MobilityAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    public static final Supplier<AttachmentType<MobilityState>> STATE =
            REGISTRY.register("mobility_state", () -> AttachmentType.builder(() -> new MobilityState()).build());

    /** Game time of the last landing seen by the server via a fall event. -1 if none. */
    public static final Supplier<AttachmentType<LandingMark>> LANDING =
            REGISTRY.register("last_landing", () -> AttachmentType.builder(() -> new LandingMark()).build());

    /** Wings open, for everyone who sees this player. The player's own client goes by its {@link MobilityState}. */
    public static final Supplier<AttachmentType<Boolean>> GLIDING =
            REGISTRY.register("gliding", () -> AttachmentType.builder(() -> false)
                    .sync((holder, to) -> holder != to, ByteBufCodecs.BOOL).build());

    /** Curled up in a roll, for everyone who sees this player. {@link LowBody} reads and changes it. */
    static final Supplier<AttachmentType<Boolean>> LOW_BODY =
            REGISTRY.register("low_body", () -> AttachmentType.builder(() -> false)
                    .sync((holder, to) -> holder != to, ByteBufCodecs.BOOL).build());

    private MobilityAttachments() {
    }

    public static MobilityState state(Player player) {
        return player.getData(STATE);
    }

    /** Whether this player's ash wings are open, on either side and for any player. */
    public static boolean gliding(Player player) {
        return player.isLocalPlayer() || !player.level().isClientSide() ? state(player).gliding()
                : player.getData(GLIDING);
    }

    public static LandingMark landing(Player player) {
        return player.getData(LANDING);
    }

    /** Small mutable holder for the last landing time. */
    public static final class LandingMark {
        public long time = -1L;
    }
}
