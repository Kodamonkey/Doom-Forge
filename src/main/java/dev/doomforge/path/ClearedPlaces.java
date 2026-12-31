package dev.doomforge.path;

import dev.doomforge.murk.Murk;
import dev.doomforge.path.core.PlaceKind;
import dev.doomforge.progress.core.Seal;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** The places whose guardian has fallen, so that nobody is sent there again without having to load them. */
public final class ClearedPlaces extends SavedData {
    private static final String NAME = "doomforge_cleared_places";

    private final Map<PlaceKind, LongOpenHashSet> traps = new EnumMap<>(PlaceKind.class);

    static ClearedPlaces of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(ClearedPlaces::new, ClearedPlaces::load), NAME);
    }

    /**
     * The trap of a guardian is spent. Also for one that was spent before anybody wrote it down.
     *
     * @param guardian id of the entity type that came out of it
     */
    public static void spent(ServerLevel level, String guardian, BlockPos trap) {
        PlaceKind kind = kind(guardian);
        if (kind != null && level.dimension() == Level.OVERWORLD) {
            ClearedPlaces all = of(level);
            if (all.traps.computeIfAbsent(kind, k -> new LongOpenHashSet()).add(trap.asLong())) {
                all.setDirty();
            }
        }
    }

    @Nullable
    private static PlaceKind kind(String guardian) {
        ResourceLocation id = ResourceLocation.tryParse(guardian);
        for (Seal seal : Seal.values()) {
            if (id != null && id.getPath().equals(seal.name().toLowerCase(Locale.ROOT))) {
                return PlaceKind.of(seal);
            }
        }
        return null;
    }

    /** The traps of the guardians that have fallen in places of this kind. In a ruin with one, that is its middle. */
    public static Set<Long> fallen(ServerLevel level, PlaceKind kind) {
        LongOpenHashSet some = of(level).traps.get(kind);
        return some == null ? Set.of() : Set.copyOf(some);
    }

    /** Whether there is nothing left to do at this place. Forges are each player's own business. */
    static boolean isCleared(ServerLevel level, PlaceKind kind, BlockPos place) {
        return kind == PlaceKind.HEART ? Murk.healedNear(level, place, kind.around()) : of(level).spentNear(kind, place);
    }

    private boolean spentNear(PlaceKind kind, BlockPos place) {
        LongOpenHashSet some = traps.get(kind);
        if (some != null) {
            for (long trap : some) {
                if (Places.within(kind, place, BlockPos.getX(trap), BlockPos.getZ(trap))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static ClearedPlaces load(CompoundTag tag, HolderLookup.Provider registries) {
        ClearedPlaces all = new ClearedPlaces();
        for (String id : tag.getAllKeys()) {
            Optional<PlaceKind> kind = PlaceKind.byId(id);
            kind.ifPresent(k -> all.traps.put(k, new LongOpenHashSet(tag.getLongArray(id))));
        }
        return all;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        traps.forEach((kind, places) -> tag.putLongArray(kind.id(), places.toLongArray()));
        return tag;
    }
}
