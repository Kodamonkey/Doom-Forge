package dev.doomforge.grave;

import dev.doomforge.DoomForge;
import dev.doomforge.grave.core.PackPlan;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * One thing in a tombstone and the slot it was in.
 *
 * @param unreadable what was on disk, when this game cannot make an item of it (its mod is gone). Kept as it
 *                   is, for the day it can be read again; {@code stack} is empty then
 */
record GraveItem(int slot, ItemStack stack, @Nullable Tag unreadable) {
    private static final String SLOT = "slot";
    private static final String ITEM = "item";

    GraveItem(int slot, ItemStack stack) {
        this(slot, stack, null);
    }

    boolean readable() {
        return unreadable == null;
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(SLOT, slot);
        tag.put(ITEM, unreadable != null ? unreadable : saveStack(registries));
        return tag;
    }

    /** Never throws: one bad item would take the whole tombstone with it. */
    private Tag saveStack(HolderLookup.Provider registries) {
        try {
            return stack.save(registries);
        } catch (RuntimeException e) {
            DoomForge.LOGGER.error("A tombstone could not save all of {}: only what it is and how many", stack, e);
            CompoundTag plain = new CompoundTag();
            plain.putString("id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            plain.putInt("count", stack.getCount());
            return plain;
        }
    }

    static GraveItem load(CompoundTag tag, HolderLookup.Provider registries) {
        int slot = tag.contains(SLOT, Tag.TAG_ANY_NUMERIC) ? tag.getInt(SLOT) : PackPlan.NO_SLOT;
        Tag item = tag.get(ITEM);
        if (item == null) {
            return new GraveItem(slot, ItemStack.EMPTY, tag);
        }
        // Whole or not at all: a partial answer is the item without the part that could not be read.
        return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), item).result()
                .filter(s -> !s.isEmpty()).map(s -> new GraveItem(slot, s))
                .orElseGet(() -> new GraveItem(slot, ItemStack.EMPTY, item));
    }
}
