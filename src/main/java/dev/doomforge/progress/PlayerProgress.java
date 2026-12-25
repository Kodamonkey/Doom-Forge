package dev.doomforge.progress;

import dev.doomforge.progress.core.Ability;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.ProgressState;
import dev.doomforge.progress.core.Seal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Everything about one player's road: what they learnt and earned, and the places of the world tied to it.
 * Written and read by hand so that reading never fails: whatever is not understood is left out by itself and
 * drags nothing else with it.
 */
public final class PlayerProgress {
    private static final int NO_SLOT = -1;

    private final ProgressState state;
    /** Forges this player has lit or rested at, the oldest first. */
    private final Set<GlobalPos> forges = new LinkedHashSet<>();
    @Nullable
    private GlobalPos lastForge;
    @Nullable
    private GlobalPos lastSpark;
    private boolean guided;
    /** Slots where the flask and the guide ember were at the moment of dying; they come back there. */
    private int flaskSlot = NO_SLOT;
    private int guideSlot = NO_SLOT;

    public PlayerProgress() {
        this(new ProgressState());
    }

    private PlayerProgress(ProgressState state) {
        this.state = state;
    }

    public ProgressState state() {
        return state;
    }

    /** A view, the oldest first. */
    public Collection<GlobalPos> forges() {
        return Collections.unmodifiableCollection(forges);
    }

    public boolean knowsForge(GlobalPos forge) {
        return forges.contains(forge);
    }

    /** True if it is new to this player. */
    public boolean addForge(GlobalPos forge) {
        return forges.add(forge);
    }

    public void forgetForge(GlobalPos forge) {
        forges.remove(forge);
        if (forge.equals(lastForge)) {
            lastForge = null;
        }
    }

    /** Where they last rested. */
    public Optional<GlobalPos> lastForge() {
        return Optional.ofNullable(lastForge);
    }

    void setLastForge(GlobalPos forge) {
        lastForge = forge;
    }

    /** Where the guide ember last pointed to. For the map. */
    public Optional<GlobalPos> lastSpark() {
        return Optional.ofNullable(lastSpark);
    }

    public void setLastSpark(@Nullable GlobalPos target) {
        lastSpark = target;
    }

    /** Whether the guide ember of the start was already given. */
    boolean guided() {
        return guided;
    }

    void setGuided() {
        guided = true;
    }

    int flaskSlot() {
        return flaskSlot;
    }

    int guideSlot() {
        return guideSlot;
    }

    void carry(int flaskSlot, int guideSlot) {
        this.flaskSlot = flaskSlot;
        this.guideSlot = guideSlot;
    }

    void clearCarried() {
        carry(NO_SLOT, NO_SLOT);
    }

    CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        CompoundTag times = new CompoundTag();
        for (EmberSource source : EmberSource.values()) {
            if (state.times(source) > 0) {
                times.putInt(source.name(), state.times(source));
            }
        }
        tag.put("embers", times);
        tag.put("abilities", names(state.known()));
        tag.put("seals", names(state.seals()));
        tag.putInt("flask", state.storedCharges());
        ListTag places = new ListTag();
        forges.forEach(f -> places.add(StringTag.valueOf(write(f))));
        tag.put("forges", places);
        if (lastForge != null) {
            tag.putString("last_forge", write(lastForge));
        }
        if (lastSpark != null) {
            tag.putString("last_spark", write(lastSpark));
        }
        tag.putBoolean("guided", guided);
        tag.putInt("flask_slot", flaskSlot);
        tag.putInt("guide_slot", guideSlot);
        return tag;
    }

    static PlayerProgress read(CompoundTag tag) {
        Map<EmberSource, Integer> times = new EnumMap<>(EmberSource.class);
        CompoundTag stored = tag.getCompound("embers");
        for (EmberSource source : EmberSource.values()) {
            times.put(source, stored.getInt(source.name()));
        }
        PlayerProgress p = new PlayerProgress(new ProgressState(times, values(tag, "abilities", Ability.values()),
                values(tag, "seals", Seal.values()), tag.getInt("flask")));
        for (Tag place : tag.getList("forges", Tag.TAG_STRING)) {
            GlobalPos forge = readPlace(place.getAsString());
            if (forge != null) {
                p.forges.add(forge);
            }
        }
        p.lastForge = readPlace(tag.getString("last_forge"));
        p.lastSpark = readPlace(tag.getString("last_spark"));
        p.guided = tag.getBoolean("guided");
        if (tag.contains("flask_slot") && tag.contains("guide_slot")) {
            p.carry(tag.getInt("flask_slot"), tag.getInt("guide_slot"));
        }
        return p;
    }

    private static ListTag names(Collection<? extends Enum<?>> values) {
        ListTag list = new ListTag();
        values.forEach(v -> list.add(StringTag.valueOf(v.name())));
        return list;
    }

    private static <E extends Enum<E>> List<E> values(CompoundTag tag, String key, E[] all) {
        List<E> found = new ArrayList<>();
        for (Tag name : tag.getList(key, Tag.TAG_STRING)) {
            for (E value : all) {
                if (value.name().equals(name.getAsString())) {
                    found.add(value);
                }
            }
        }
        return found;
    }

    private static String write(GlobalPos place) {
        BlockPos p = place.pos();
        return place.dimension().location() + " " + p.getX() + " " + p.getY() + " " + p.getZ();
    }

    @Nullable
    private static GlobalPos readPlace(String text) {
        String[] parts = text.split(" ");
        ResourceLocation dimension = parts.length == 4 ? ResourceLocation.tryParse(parts[0]) : null;
        if (dimension == null) {
            return null;
        }
        try {
            return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), new BlockPos(
                    Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3])));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
