package dev.doomforge.path;

import dev.doomforge.DoomForge;
import dev.doomforge.path.core.Hint;
import dev.doomforge.path.core.KnownPlaces;
import dev.doomforge.path.core.KnownPlaces.Known;
import dev.doomforge.path.core.PlaceKind;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * What a player has seen of the road: the places they came near to, all of them in the overworld, and the advice they
 * have been given. Saved, kept on death and sent to its owner only. Immutable: any change puts another in its place.
 */
public record PlayerPath(KnownPlaces places, Set<Hint> told) {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);
    private static final PlayerPath NEW = new PlayerPath(KnownPlaces.NONE, Set.of());

    private static final StreamCodec<RegistryFriendlyByteBuf, PlayerPath> STREAM_CODEC =
            ByteBufCodecs.COMPOUND_TAG.map(PlayerPath::read, PlayerPath::write).cast();

    public static final Supplier<AttachmentType<PlayerPath>> DATA = REGISTRY.register("path",
            () -> AttachmentType.builder(() -> NEW).serialize(new Disk()).copyOnDeath()
                    .sync((holder, to) -> holder == to, STREAM_CODEC).build());

    public PlayerPath {
        told = Set.copyOf(told);
    }

    /** On a client, only the local player's is true. */
    public static PlayerPath of(Player player) {
        return player.getData(DATA);
    }

    public PlayerPath with(KnownPlaces now) {
        return new PlayerPath(now, told);
    }

    /** Having told them this. */
    public PlayerPath with(Hint hint) {
        Set<Hint> more = EnumSet.of(hint);
        more.addAll(told);
        return new PlayerPath(places, more);
    }

    /** Somebody who needs no advice, but may not know that there is a guide, nor how the forms come out once they learn one. */
    public static PlayerPath veteran() {
        return new PlayerPath(KnownPlaces.NONE, EnumSet.complementOf(EnumSet.of(Hint.GUIDE, Hint.FORMS)));
    }

    /** Anything that is not understood is left out by itself. */
    static PlayerPath read(CompoundTag tag) {
        List<Known> places = new ArrayList<>();
        for (Tag each : tag.getList("places", Tag.TAG_COMPOUND)) {
            CompoundTag place = (CompoundTag) each;
            PlaceKind.byId(place.getString("kind")).ifPresent(kind -> places.add(new Known(kind, place.getInt("x"),
                    place.getInt("y"), place.getInt("z"), place.getBoolean("cleared"))));
        }
        Set<Hint> told = EnumSet.noneOf(Hint.class);
        for (Tag name : tag.getList("told", Tag.TAG_STRING)) {
            Hint.byId(name.getAsString()).ifPresent(told::add);
        }
        return new PlayerPath(new KnownPlaces(places), told);
    }

    CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Known known : places.all()) {
            CompoundTag place = new CompoundTag();
            place.putString("kind", known.kind().id());
            place.putInt("x", known.x());
            place.putInt("y", known.y());
            place.putInt("z", known.z());
            place.putBoolean("cleared", known.cleared());
            list.add(place);
        }
        tag.put("places", list);
        ListTag names = new ListTag();
        told.forEach(hint -> names.add(StringTag.valueOf(hint.id())));
        tag.put("told", names);
        return tag;
    }

    private static final class Disk implements IAttachmentSerializer<CompoundTag, PlayerPath> {
        @Override
        public PlayerPath read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider registries) {
            return PlayerPath.read(tag);
        }

        @Override
        public CompoundTag write(PlayerPath path, HolderLookup.Provider registries) {
            return path.write();
        }
    }
}
