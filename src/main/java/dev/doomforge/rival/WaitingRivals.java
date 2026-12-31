package dev.doomforge.rival;

import dev.doomforge.rival.RivalRecord.Spot;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Which rivals wait for whom, and where, for the whole world. The rival keeps the rest itself; this is what a player
 * far away can know of it.
 */
final class WaitingRivals extends SavedData {
    private static final String NAME = "doomforge_rivals";

    private record Entry(ResourceKey<Level> dimension, Vec3 at, Set<UUID> players) {}

    private final Map<UUID, Entry> waiting = new LinkedHashMap<>();

    static WaitingRivals of(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(WaitingRivals::new, WaitingRivals::load), NAME);
    }

    void add(ServerPlayer dead, Rival rival, Vec3 at) {
        Entry old = waiting.get(rival.getUUID());
        Set<UUID> players = new HashSet<>(old == null ? Set.of() : old.players);
        players.add(dead.getUUID());
        waiting.put(rival.getUUID(), new Entry(rival.level().dimension(), at, players));
        setDirty();
        tell(dead);
        if (old != null && !old.at.equals(at)) {
            tell(dead.server, old.players); // It has moved.
        }
    }

    private void tell(MinecraftServer server, Set<UUID> players) {
        server.getPlayerList().getPlayers().stream().filter(p -> players.contains(p.getUUID())).forEach(this::tell);
    }

    /** Whether this rival killed them and was waiting for them. */
    boolean awaits(UUID rival, ServerPlayer player) {
        Entry entry = waiting.get(rival);
        return entry != null && entry.players.contains(player.getUUID());
    }

    /** It has been defeated, or is gone in any other way. */
    void forget(MinecraftServer server, UUID rival) {
        Entry gone = waiting.remove(rival);
        if (gone != null) {
            setDirty();
            tell(server, gone.players);
        }
    }

    /** Sends a player where they are waiting for them. */
    void tell(ServerPlayer player) {
        List<Spot> spots = new ArrayList<>();
        for (Entry entry : waiting.values()) {
            if (entry.players.contains(player.getUUID())) {
                spots.add(new Spot(entry.dimension, entry.at));
            }
        }
        ClavoBridge.waitsFor(player).ifPresent(spots::add);
        player.setData(RivalRecord.MARKS, List.copyOf(spots));
    }

    /** Whatever is missing or makes no sense is left out. */
    private static WaitingRivals load(CompoundTag tag, HolderLookup.Provider registries) {
        WaitingRivals all = new WaitingRivals();
        for (Tag each : tag.getList("waiting", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) each;
            ResourceLocation dimension = ResourceLocation.tryParse(entry.getString("dimension"));
            if (!entry.hasUUID("rival") || dimension == null) {
                continue;
            }
            Set<UUID> players = new HashSet<>();
            for (Tag player : entry.getList("players", Tag.TAG_INT_ARRAY)) {
                if (((IntArrayTag) player).getAsIntArray().length == 4) {
                    players.add(NbtUtils.loadUUID(player));
                }
            }
            all.waiting.put(entry.getUUID("rival"), new Entry(ResourceKey.create(Registries.DIMENSION, dimension),
                    new Vec3(entry.getDouble("x"), entry.getDouble("y"), entry.getDouble("z")), players));
        }
        return all;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        waiting.forEach((rival, e) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("rival", rival);
            entry.putString("dimension", e.dimension.location().toString());
            entry.putDouble("x", e.at.x);
            entry.putDouble("y", e.at.y);
            entry.putDouble("z", e.at.z);
            ListTag players = new ListTag();
            e.players.forEach(p -> players.add(NbtUtils.createUUID(p)));
            entry.put("players", players);
            list.add(entry);
        });
        tag.put("waiting", list);
        return tag;
    }
}
