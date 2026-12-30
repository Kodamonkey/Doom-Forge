package dev.doomforge.playtest;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;

/**
 * What a player has and what their world remembers, as this version of the mod would write it now, and what is missing
 * of what another version wrote. The sample worlds bring theirs, made by the version that saved them (saved.snbt).
 */
final class WorldRecord {
    /** Blocks around the player within which what they built and who is there counts. */
    private static final int AROUND = 48;
    private static final String MOD = "doomforge";

    private WorldRecord() {
    }

    /** On the server. Everything near the player has to be loaded. */
    static CompoundTag take(ServerPlayer player) {
        CompoundTag whole = player.saveWithoutId(new CompoundTag());
        CompoundTag attached = whole.getCompound("neoforge:attachments");
        CompoundTag progress = attached.getCompound(MOD + ":progress");
        CompoundTag path = attached.getCompound(MOD + ":path");
        ServerLevel overworld = player.server.overworld();

        CompoundTag record = new CompoundTag();
        record.put("inventory", bySlot(whole.getList("Inventory", Tag.TAG_COMPOUND)));
        record.put("ender_chest", bySlot(whole.getList("EnderItems", Tag.TAG_COMPOUND)));
        record.put("tree", some(progress, "abilities", "embers", "flask", "guided"));
        record.put("seals", some(progress, "seals"));
        CompoundTag forges = some(progress, "forges", "last_forge");
        forges.put("lit", data("progress.LitForges", "of", ServerLevel.class, overworld));
        record.put("forges", forges);
        CompoundTag map = some(progress, "last_spark");
        map.merge(some(path, "places", "told"));
        map.put("cleared", data("path.ClearedPlaces", "of", ServerLevel.class, overworld));
        map.put("murk", data("murk.MurkWorld", "data", ServerLevel.class, overworld));
        record.put("map", map);
        record.put("graves", attached.getCompound(MOD + ":graves"));
        CompoundTag rivals = some(attached, MOD + ":rival_record");
        rivals.put("waiting", data("rival.WaitingRivals", "of", MinecraftServer.class, player.server));
        record.put("rivals", rivals);
        record.put("deep_forge", attached.getCompound(MOD + ":deep_deeds"));
        CompoundTag saga = some(attached, MOD + ":saga");
        saga.put("world", data("saga.SagaWorld", "saved", MinecraftServer.class, player.server));
        record.put("saga", saga);
        record.put("advancements", advancements(player));
        record.put("person", some(whole, "XpLevel", "XpP", "SpawnX", "SpawnY", "SpawnZ", "SpawnDimension", "Dimension", "Pos"));
        record.put("built", built(player));
        record.put("beings", beings(player));
        return record;
    }

    private static CompoundTag some(CompoundTag from, String... keys) {
        CompoundTag some = new CompoundTag();
        for (String key : keys) {
            if (from.contains(key)) {
                some.put(key, from.get(key).copy());
            }
        }
        return some;
    }

    private static CompoundTag bySlot(ListTag items) {
        CompoundTag slots = new CompoundTag();
        for (Tag each : items) {
            CompoundTag item = ((CompoundTag) each).copy();
            String slot = "slot_" + (item.getByte("Slot") & 255);
            item.remove("Slot");
            slots.put(slot, item);
        }
        return slots;
    }

    /** What one of the mod's lists of the world would write. They keep to themselves, so they are asked by name. Empty if there is none yet. */
    private static <T> CompoundTag data(String owner, String getter, Class<T> of, T from) {
        try {
            var method = Class.forName("dev.doomforge." + owner).getDeclaredMethod(getter, of);
            method.setAccessible(true);
            ServerLevel any = from instanceof ServerLevel level ? level : ((MinecraftServer) from).overworld();
            SavedData data = (SavedData) method.invoke(null, from);
            return data == null ? new CompoundTag() : data.save(new CompoundTag(), any.registryAccess());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(owner, e);
        }
    }

    /** Without those that only teach recipes. */
    private static CompoundTag advancements(ServerPlayer player) {
        ListTag done = new ListTag();
        for (AdvancementHolder each : player.server.getAdvancements().getAllAdvancements()) {
            if (each.id().getNamespace().equals(MOD) && each.id().getPath().startsWith("path/")
                    && player.getAdvancements().getOrStartProgress(each).isDone()) {
                done.add(StringTag.valueOf(each.id().getPath()));
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.put("done", done);
        return tag;
    }

    /** Every block nearby that keeps something of its own: chests, beds, forges, what the ruins have. */
    private static CompoundTag built(ServerPlayer player) {
        CompoundTag built = new CompoundTag();
        int chunks = AROUND / 16 + 1;
        for (int i = -chunks; i <= chunks; i++) {
            for (int j = -chunks; j <= chunks; j++) {
                LevelChunk chunk = player.serverLevel().getChunkSource()
                        .getChunkNow(player.chunkPosition().x + i, player.chunkPosition().z + j);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity each : chunk.getBlockEntities().values()) {
                    BlockPos at = each.getBlockPos();
                    if (at.closerThan(player.blockPosition(), AROUND)) {
                        CompoundTag block = NbtUtils.writeBlockState(each.getBlockState());
                        if (each instanceof Container) {
                            block.put("items", bySlot(each.saveWithoutMetadata(player.registryAccess())
                                    .getList("Items", Tag.TAG_COMPOUND)));
                        }
                        built.put(at.getX() + "_" + at.getY() + "_" + at.getZ(), block);
                    }
                }
            }
        }
        return built;
    }

    /** Whoever nearby is of this mod or has a name. */
    private static CompoundTag beings(ServerPlayer player) {
        CompoundTag beings = new CompoundTag();
        for (LivingEntity each : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(player.blockPosition()).inflate(AROUND), e -> !(e instanceof Player))) {
            ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(each.getType());
            if (type.getNamespace().equals(MOD) || each.hasCustomName()) {
                CompoundTag being = some(each.saveWithoutId(new CompoundTag()), "CustomName", "Health", "Home");
                being.putString("id", type.toString());
                beings.put(each.getStringUUID(), being);
            }
        }
        return beings;
    }

    /**
     * What of {@code before} is not in {@code now}, each with the way to it. Whatever is new there is not a loss, and
     * the order of a list means nothing.
     */
    static List<String> lost(CompoundTag before, CompoundTag now) {
        List<String> lost = new ArrayList<>();
        compare("", before, now, lost);
        return lost;
    }

    private static void compare(String path, Tag before, @Nullable Tag now, List<String> lost) {
        if (now == null) {
            lost.add(path + " was " + before + " and is gone");
        } else if (before instanceof CompoundTag had && now instanceof CompoundTag has) {
            for (String key : had.getAllKeys()) {
                compare(path.isEmpty() ? key : path + "." + key, had.get(key), has.get(key), lost);
            }
        } else if (before instanceof ListTag || before instanceof LongArrayTag) {
            List<Tag> left = elements(now);
            for (Tag each : elements(before)) {
                Tag same = left.stream().filter(other -> same(each, other)).findFirst().orElse(null);
                if (same == null) {
                    lost.add(path + " had " + each + " and now has " + now);
                } else {
                    left.remove(same);
                }
            }
        } else if (!before.equals(now)) {
            lost.add(path + " was " + before + " and is " + now);
        }
    }

    private static boolean same(Tag before, Tag now) {
        List<String> lost = new ArrayList<>();
        compare("", before, now, lost);
        return lost.isEmpty();
    }

    private static List<Tag> elements(Tag list) {
        return list instanceof CollectionTag<?> tags ? new ArrayList<>(tags) : new ArrayList<>();
    }
}
