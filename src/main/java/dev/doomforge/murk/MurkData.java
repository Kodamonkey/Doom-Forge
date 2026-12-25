package dev.doomforge.murk;

import dev.doomforge.murk.core.Clearings;
import dev.doomforge.murk.core.Clearings.Spot;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

/** What a world remembers about its fog: around which spawn it was laid, what was cleared and how it ended. */
final class MurkData extends SavedData {
    static final String NAME = "doomforge_murk";
    private static final int SPOT_NUMBERS = 4;

    /** Where the spawn was the first time: moving it later must not move the fog over somebody's house. */
    private final BlockPos spawn;
    private final Map<BlockPos, Spot> standing = new LinkedHashMap<>();
    private final Map<BlockPos, Spot> lasting = new LinkedHashMap<>();
    private boolean golden;

    MurkData(BlockPos spawn) {
        this.spawn = spawn.immutable();
        setDirty();
    }

    static Factory<MurkData> factory(BlockPos spawn) {
        return new Factory<>(() -> new MurkData(spawn), (tag, registries) -> load(tag, spawn));
    }

    /** Whatever is missing or does not make sense is left out. */
    private static MurkData load(CompoundTag tag, BlockPos spawnNow) {
        boolean knows = tag.contains("spawn_x", Tag.TAG_ANY_NUMERIC) && tag.contains("spawn_z", Tag.TAG_ANY_NUMERIC);
        MurkData data = new MurkData(knows ? new BlockPos(tag.getInt("spawn_x"), 0, tag.getInt("spawn_z")) : spawnNow);
        data.golden = tag.getBoolean("golden");
        read(tag, "standing", data.standing, false);
        read(tag, "lasting", data.lasting, true);
        data.setDirty(!knows);
        return data;
    }

    private static void read(CompoundTag tag, String name, Map<BlockPos, Spot> into, boolean lasting) {
        for (Tag entry : tag.getList(name, Tag.TAG_INT_ARRAY)) {
            int[] n = ((net.minecraft.nbt.IntArrayTag) entry).getAsIntArray();
            if (n.length >= SPOT_NUMBERS && n[3] > 0) {
                into.put(new BlockPos(n[0], n[1], n[2]), new Spot(n[0], n[1], n[2], n[3], lasting));
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("spawn_x", spawn.getX());
        tag.putInt("spawn_z", spawn.getZ());
        tag.putBoolean("golden", golden);
        tag.put("standing", write(standing));
        tag.put("lasting", write(lasting));
        return tag;
    }

    private static ListTag write(Map<BlockPos, Spot> spots) {
        ListTag list = new ListTag();
        spots.values().forEach(s -> list.add(new net.minecraft.nbt.IntArrayTag(
                new int[] {s.x(), s.y(), s.z(), s.radius()})));
        return list;
    }

    /** Each of these returns whether anything is different now. */
    boolean add(Spot spot) {
        Map<BlockPos, Spot> spots = spot.lasting() ? lasting : standing;
        return !spot.equals(spots.put(new BlockPos(spot.x(), spot.y(), spot.z()), spot));
    }

    boolean remove(BlockPos center) {
        return standing.remove(center) != null;
    }

    boolean setGolden(boolean value) {
        boolean changed = golden != value;
        golden = value;
        return changed;
    }

    /** Only for tests: nothing in the game takes back what a heart cleared. */
    boolean forgetClearings() {
        boolean changed = !standing.isEmpty() || !lasting.isEmpty();
        standing.clear();
        lasting.clear();
        return changed;
    }

    BlockPos spawn() {
        return spawn;
    }

    boolean golden() {
        return golden;
    }

    Clearings clearings() {
        java.util.List<Spot> all = new java.util.ArrayList<>(lasting.values());
        all.addAll(standing.values());
        return new Clearings(all);
    }
}
