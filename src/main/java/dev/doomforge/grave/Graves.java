package dev.doomforge.grave;

import dev.doomforge.DoomForge;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The tombstones of a player. They live in the player and not in the world: the pack and the tombstone are
 * written in the same file at the same moment, so a crash can neither copy nor lose anything. Only the owner's
 * client is told about them, and only where they stand.
 */
public final class Graves {
    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DoomForge.MOD_ID);

    private static final StreamCodec<RegistryFriendlyByteBuf, Graves> PLACES = StreamCodec.of(
            (buf, g) -> buf.writeCollection(g.visible(), (b, grave) -> grave.write(buf)),
            buf -> {
                Graves graves = new Graves();
                graves.all.addAll(buf.readList(b -> Grave.read(buf)));
                return graves;
            });

    public static final Supplier<AttachmentType<Graves>> DATA = REGISTRY.register("graves",
            () -> AttachmentType.builder(() -> new Graves()).serialize(new Disk()).copyOnDeath()
                    // As they are. By default they would be written and read again, with nobody to catch an error.
                    .copyHandler((graves, holder, registries) -> graves)
                    .sync((holder, to) -> holder == to, PLACES).build());

    static final Supplier<AttachmentType<Footing>> FOOTING = REGISTRY.register("footing", Footing::type);

    private final List<Grave> all = new ArrayList<>();
    /** Tombstones that cannot be read at all, kept as they were on disk. */
    private final List<Tag> illegible = new ArrayList<>();

    public static Graves of(Player player) {
        return player.getData(DATA);
    }

    /** All that stand somewhere, oldest first. */
    public List<Grave> all() {
        return Collections.unmodifiableList(all);
    }

    /** The ones worth going to. */
    public List<Grave> visible() {
        return all.stream().filter(g -> !g.dormant()).toList();
    }

    void add(ServerPlayer owner, Grave grave) {
        all.add(grave);
        owner.syncData(DATA);
    }

    void remove(ServerPlayer owner, Grave grave) {
        all.remove(grave);
        owner.syncData(DATA);
    }

    /** Takes the tombstones that stand where {@code from} says to another place. */
    public static void move(ServerPlayer owner, Predicate<GraveSpot> from, GraveSpot to) {
        boolean moved = false;
        for (Grave grave : of(owner).all) {
            if (from.test(grave.spot())) {
                grave.moveTo(to);
                moved = true;
            }
        }
        if (moved) {
            owner.syncData(DATA);
        }
    }

    private static final class Disk implements IAttachmentSerializer<CompoundTag, Graves> {
        private static final String LIST = "graves";

        @Override
        public Graves read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider registries) {
            Graves graves = new Graves();
            ListTag list = tag.getList(LIST, Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag one = list.getCompound(i);
                Grave grave = null;
                try {
                    grave = Grave.load(one, registries);
                } catch (RuntimeException e) {
                    DoomForge.LOGGER.error("Could not read a tombstone. It stays on disk as it is", e);
                }
                if (grave == null) {
                    graves.illegible.add(one);
                } else {
                    graves.all.add(grave);
                }
            }
            return graves;
        }

        @Override
        public CompoundTag write(Graves graves, HolderLookup.Provider registries) {
            if (graves.all.isEmpty() && graves.illegible.isEmpty()) {
                return null;
            }
            ListTag list = new ListTag();
            for (Grave grave : graves.all) {
                list.add(grave.save(registries));
            }
            list.addAll(graves.illegible);
            CompoundTag tag = new CompoundTag();
            tag.put(LIST, list);
            return tag;
        }
    }
}
