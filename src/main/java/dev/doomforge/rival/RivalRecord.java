package dev.doomforge.rival;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.DoomForge;
import dev.doomforge.path.Deeds;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.rival.core.SpawnRule;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * What a player and the rivals have between them.
 *
 * @param victories how many of each kind this player has defeated, by the name of its {@link EmberSource} in lower case
 * @param lastCame  game time at which one last came by itself near this player, or {@link SpawnRule#NEVER}
 */
public record RivalRecord(Map<String, Integer> victories, long lastCame) {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);
    private static final RivalRecord NONE = new RivalRecord(Map.of(), SpawnRule.NEVER);

    /** Lenient and optional: decoding never fails. */
    private static final Codec<RivalRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.INT).lenientOptionalFieldOf("victories", Map.of())
                    .forGetter(RivalRecord::victories),
            Codec.LONG.lenientOptionalFieldOf("last_came", SpawnRule.NEVER).forGetter(RivalRecord::lastCame)
    ).apply(i, RivalRecord::new));

    /** Saved and kept on death. The server's business only. */
    static final Supplier<AttachmentType<RivalRecord>> DATA = REGISTRY.register("rival_record",
            () -> AttachmentType.builder(() -> NONE).serialize(CODEC).copyOnDeath().build());

    /** Where somebody waits for this player. */
    public record Spot(ResourceKey<Level> dimension, Vec3 at) {
        private static final StreamCodec<ByteBuf, Spot> STREAM_CODEC = StreamCodec.composite(
                ResourceKey.streamCodec(Registries.DIMENSION), Spot::dimension,
                ByteBufCodecs.VECTOR3F.map(Vec3::new, Vec3::toVector3f), Spot::at, Spot::new);
    }

    private static final StreamCodec<RegistryFriendlyByteBuf, List<Spot>> SPOTS =
            Spot.STREAM_CODEC.apply(ByteBufCodecs.list(64)).cast();

    /** For the owner's map. Not saved: it is made again from {@link WaitingRivals}, which is the one that knows. */
    static final Supplier<AttachmentType<List<Spot>>> MARKS = REGISTRY.register("rival_marks",
            () -> AttachmentType.<List<Spot>>builder(() -> List.of())
                    .sync((holder, to) -> holder == to, SPOTS).build());

    public RivalRecord {
        victories = Map.copyOf(victories);
    }

    public static RivalRecord of(Player player) {
        return player.getData(DATA);
    }

    /** How many of this kind they have defeated. */
    public static int victories(Player player, EmberSource kind) {
        return of(player).victories.getOrDefault(key(kind), 0);
    }

    static void won(ServerPlayer player, EmberSource kind) {
        RivalRecord old = of(player);
        Map<String, Integer> more = new HashMap<>(old.victories);
        more.merge(key(kind), 1, Integer::sum);
        player.setData(DATA, new RivalRecord(more, old.lastCame));
        Deeds.look(player);
    }

    static void came(ServerPlayer player, long now) {
        player.setData(DATA, new RivalRecord(of(player).victories, now));
    }

    private static String key(EmberSource kind) {
        return kind.name().toLowerCase(Locale.ROOT);
    }

    /** Where they are waiting for the player of this client, or for this one on a server. */
    public static List<Spot> marks(Player player) {
        return player.getData(MARKS);
    }
}
