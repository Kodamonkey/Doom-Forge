package dev.doomforge.progress;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Where the lit forges of one dimension are, so that asking whether one is near never looks at blocks. */
final class LitForges extends SavedData {
    private static final Factory<LitForges> FACTORY = new Factory<>(LitForges::new, LitForges::load);

    private final LongOpenHashSet places = new LongOpenHashSet();

    static LitForges of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "doomforge_lit_forges");
    }

    private static LitForges load(CompoundTag tag, HolderLookup.Provider registries) {
        LitForges forges = new LitForges();
        for (long place : tag.getLongArray("places")) {
            forges.places.add(place);
        }
        return forges;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("places", places.toLongArray());
        return tag;
    }

    void add(BlockPos pos) {
        if (places.add(pos.asLong())) {
            setDirty();
        }
    }

    void remove(BlockPos pos) {
        if (places.remove(pos.asLong())) {
            setDirty();
        }
    }

    boolean has(BlockPos pos) {
        return places.contains(pos.asLong());
    }

    boolean near(double x, double y, double z, double radius) {
        for (LongIterator it = places.iterator(); it.hasNext(); ) {
            long place = it.nextLong();
            double dx = BlockPos.getX(place) + 0.5 - x;
            double dy = BlockPos.getY(place) + 0.5 - y;
            double dz = BlockPos.getZ(place) + 0.5 - z;
            if (dx * dx + dy * dy + dz * dz <= radius * radius) {
                return true;
            }
        }
        return false;
    }
}
