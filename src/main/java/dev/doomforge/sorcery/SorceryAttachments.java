package dev.doomforge.sorcery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.core.Vec;
import io.netty.handler.codec.DecoderException;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Per-player sorcery data. {@link #STATE} is saved and synced to its owner only,, {@link #FARNESS}
 * and {@link #EDGE} are what everybody else sees of it. The state is not copied
 * on death, so a respawned player starts with full essence and no cooldowns; leaving the End keeps
 * it (NeoForge copies every serialized attachment on a non-death clone).
 *
 * <p>Sync replaces the client's object on every packet: client code must never keep a
 * {@link SorceryState} between ticks and always re-read it through {@link #state(Player)}.
 */
public final class SorceryAttachments {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    /**
     * Disk format. Every field is lenient and optional with a default, and the state constructor
     * sanitizes the values, so decoding never fails: the End-exit copy does not catch codec errors.
     * Farness is left out on purpose: it is held with a key, and nobody holds it when a world loads.
     * The Arcane Edge goes out when its caster leaves.
     */
    public static final Codec<SorceryState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.lenientOptionalFieldOf("essence", 0f).forGetter(SorceryState::essence),
            Codec.INT.lenientOptionalFieldOf("regen_delay", 0).forGetter(SorceryState::regenDelay),
            Codec.INT.listOf().lenientOptionalFieldOf("cooldowns", List.of())
                    .forGetter(s -> Arrays.stream(s.cooldownsCopy()).boxed().toList()),
            Codec.INT.lenientOptionalFieldOf("aegis_ticks", 0).forGetter(SorceryState::aegisTicks),
            Codec.DOUBLE.lenientOptionalFieldOf("aegis_x", 0.0).forGetter(s -> s.aegisFacing().x()),
            Codec.DOUBLE.lenientOptionalFieldOf("aegis_y", 0.0).forGetter(s -> s.aegisFacing().y()),
            Codec.DOUBLE.lenientOptionalFieldOf("aegis_z", 0.0).forGetter(s -> s.aegisFacing().z())
    ).apply(instance, (essence, regenDelay, cooldowns, aegisTicks, x, y, z) -> new SorceryState(
            essence, regenDelay, cooldowns.stream().mapToInt(Integer::intValue).toArray(), aegisTicks,
            new Vec(x, y, z))));

    /** Upper bound on the cooldown list length read from the wire, so a bad packet cannot allocate much. */
    private static final int MAX_WIRE_COOLDOWNS = 64;

    /** Network format: the fields of {@link #CODEC} in the same order, then Farness and the Arcane Edge. The constructor sanitizes what it reads. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SorceryState> STREAM_CODEC = StreamCodec.of(
            (buf, s) -> {
                buf.writeFloat(s.essence());
                buf.writeVarInt(s.regenDelay());
                int[] cooldowns = s.cooldownsCopy();
                buf.writeVarInt(cooldowns.length);
                for (int cooldown : cooldowns) {
                    buf.writeVarInt(cooldown);
                }
                buf.writeVarInt(s.aegisTicks());
                buf.writeDouble(s.aegisFacing().x());
                buf.writeDouble(s.aegisFacing().y());
                buf.writeDouble(s.aegisFacing().z());
                buf.writeBoolean(s.farnessUp());
                buf.writeVarInt(s.edgeTicks());
            },
            buf -> {
                float essence = buf.readFloat();
                int regenDelay = buf.readVarInt();
                int count = buf.readVarInt();
                if (count < 0 || count > MAX_WIRE_COOLDOWNS) {
                    throw new DecoderException("Bad sorcery cooldown count: " + count);
                }
                int[] cooldowns = new int[count];
                for (int i = 0; i < cooldowns.length; i++) {
                    cooldowns[i] = buf.readVarInt();
                }
                int aegisTicks = buf.readVarInt();
                Vec facing = new Vec(buf.readDouble(), buf.readDouble(), buf.readDouble());
                return new SorceryState(essence, regenDelay, cooldowns, aegisTicks, facing, buf.readBoolean(), buf.readVarInt());
            });

    public static final Supplier<AttachmentType<SorceryState>> STATE = REGISTRY.register("sorcery_state",
            () -> AttachmentType.builder(holder -> SorceryState.full(
                            holder instanceof Player player ? SorceryStats.tuning(player) : ServerConfig.sorcery()))
                    .serialize(CODEC)
                    .sync((holder, to) -> holder == to, STREAM_CODEC)
                    .build());

    /** Farness is up, for everyone who sees the player, also those who arrive later. Not saved. */
    public static final Supplier<AttachmentType<Boolean>> FARNESS = REGISTRY.register("farness",
            () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    /** The blade is lit by the Arcane Edge, for everyone who sees the player. Not saved. */
    public static final Supplier<AttachmentType<Boolean>> EDGE = REGISTRY.register("arcane_edge",
            () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    /** On a projectile held off by Farness, on each side by itself. Not saved. */
    static final Supplier<AttachmentType<FarnessField.HeldFlight>> HELD_FLIGHT = REGISTRY.register("held_flight",
            () -> AttachmentType.builder(() -> FarnessField.HeldFlight.NONE).build());

    /** Server only, not saved: the spell being charged and since when. */
    public static final Supplier<AttachmentType<ChargeMark>> CHARGE =
            REGISTRY.register("bolt_charge", () -> AttachmentType.builder(() -> new ChargeMark()).build());

    private SorceryAttachments() {
    }

    public static SorceryState state(Player player) {
        return player.getData(STATE);
    }

    /** Whether everybody sees this player's blade lit. */
    public static boolean edgeLit(Player player) {
        return Boolean.TRUE.equals(player.getExistingDataOrNull(EDGE));
    }

    public static ChargeMark charge(Player player) {
        return player.getData(CHARGE);
    }

    /** Small mutable holder for the start of a charge. One spell at a time. */
    public static final class ChargeMark {
        private Spell spell;
        private long start;
        private int count;
        private boolean paused;

        public void begin(Spell spell, long now) {
            this.spell = spell;
            this.start = now;
            paused = false;
            if (!SpellHands.leaveSwordFree(spell)) {
                count++;
            }
        }

        /** The charge does not grow in this tick. */
        public void pause() {
            start++;
            paused = true;
        }

        /** It grows again. True if it had stopped. */
        public boolean resume() {
            boolean was = paused;
            paused = false;
            return was;
        }

        public void clear() {
            spell = null;
        }

        /** Goes up by one with every charge that starts and takes the hands, so the combo can notice one already over. */
        public int count() {
            return count;
        }

        /** The spell being charged, or null. */
        @Nullable
        public Spell spell() {
            return spell;
        }

        /** Game time the charge of this spell started, -1 when it is not the one being charged. */
        public long startOf(Spell spell) {
            return this.spell == spell ? start : -1L;
        }
    }
}
