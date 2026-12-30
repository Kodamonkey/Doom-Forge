package dev.doomforge.mobility;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.SmoothZones;
import dev.doomforge.mobility.core.Stance;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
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

    /**
     * How this player's feet hold them, for everyone who sees them, also those who come later. The player's own client
     * does not get it: it goes ahead of the server. Always {@link Stance#NONE} without the new core.
     */
    public static final Supplier<AttachmentType<Stance>> STANCE =
            REGISTRY.register("stance", () -> AttachmentType.builder(() -> Stance.NONE)
                    .sync((holder, to) -> holder != to, ByteBufCodecs.idMapper(Stance::byId, Stance::ordinal)).build());

    private static final StreamCodec<RegistryFriendlyByteBuf, SmoothZones> ZONES = StreamCodec.of(
            (buf, zones) -> buf.writeCollection(zones.all(), (b, z) -> {
                b.writeDouble(z.x());
                b.writeDouble(z.z());
                b.writeDouble(z.from());
                b.writeDouble(z.to());
                b.writeDouble(z.low());
                b.writeDouble(z.high());
            }),
            buf -> new SmoothZones(buf.readList(b -> new SmoothZones.Zone(b.readDouble(), b.readDouble(), b.readDouble(), b.readDouble(),
                    b.readDouble(), b.readDouble()))));

    /** The ruins around this player whose edges nobody can hold on to, for their own client. */
    public static final Supplier<AttachmentType<SmoothZones>> SMOOTH =
            REGISTRY.register("smooth_zones", () -> AttachmentType.builder(() -> SmoothZones.NONE)
                    .sync((holder, to) -> holder == to, ZONES).build());

    /** Whether somebody fights this player, for their own client: hanging costs more then. Only told to whoever can hang. */
    public static final Supplier<AttachmentType<Boolean>> FOUGHT =
            REGISTRY.register("fought", () -> AttachmentType.builder(() -> false)
                    .sync((holder, to) -> holder == to, ByteBufCodecs.BOOL).build());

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

    public static Stance stance(Player player) {
        return player.getData(STANCE);
    }

    /**
     * How the feet of this player hold them now, by what this side counts. Not for the others that a client sees.
     *
     * @param now by the clock of the combo on this side
     */
    public static Stance count(Player player, long now) {
        if (!ServerConfig.newCore()) {
            return Stance.NONE;
        }
        Stance stance = CombatAttachments.data(player).feet.stance(now);
        return stance == Stance.NONE && state(player).gliding() ? Stance.GLIDE : stance;
    }

    /** On the server, which tells everyone else; on the player's own client, only for that client. */
    public static void stand(Player player, Stance stance) {
        if (stance(player) != stance) {
            player.setData(STANCE, stance);
        }
    }

    public static LandingMark landing(Player player) {
        return player.getData(LANDING);
    }

    /** Small mutable holder for the last landing, and for where the next one rolls to. */
    public static final class LandingMark {
        public long time = -1L;
        public Dir roll = Dir.ZERO;
    }
}
