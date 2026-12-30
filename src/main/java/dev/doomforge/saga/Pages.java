package dev.doomforge.saga;

import dev.doomforge.saga.core.Page;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** {@link Page Pages} to and from what Minecraft writes on the disk. Nothing changes on the way there and back. */
public final class Pages {
    private Pages() {
    }

    public static Page read(CompoundTag tag) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String name : tag.getAllKeys()) {
            values.put(name, value(tag.get(name)));
        }
        return new Page(values);
    }

    public static CompoundTag write(Page page) {
        CompoundTag tag = new CompoundTag();
        page.values().forEach((name, value) -> tag.put(name, tag(value)));
        return tag;
    }

    /** Arrays, which no page has any use for, go as they are. */
    private static Object value(Tag tag) {
        return switch (tag) {
            case CompoundTag compound -> read(compound);
            case StringTag text -> text.getAsString();
            case NumericTag number -> number.getAsNumber();
            case ListTag list -> {
                List<Object> values = new ArrayList<>();
                list.forEach(each -> values.add(value(each)));
                yield List.copyOf(values);
            }
            default -> tag.copy();
        };
    }

    private static Tag tag(Object value) {
        return switch (value) {
            case Page page -> write(page);
            case String text -> StringTag.valueOf(text);
            case Byte number -> ByteTag.valueOf(number);
            case Short number -> ShortTag.valueOf(number);
            case Integer number -> IntTag.valueOf(number);
            case Long number -> LongTag.valueOf(number);
            case Float number -> FloatTag.valueOf(number);
            case Double number -> DoubleTag.valueOf(number);
            case List<?> values -> {
                ListTag list = new ListTag();
                values.forEach(each -> list.add(tag(each)));
                yield list;
            }
            case Tag tag -> tag.copy();
            default -> throw new IllegalArgumentException("Nothing on the disk is like " + value.getClass());
        };
    }
}
