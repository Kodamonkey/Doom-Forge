package dev.doomforge.grave;

import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One tombstone: where it stands and what it holds. On a client only where it stands. */
public final class Grave {
    private final UUID id;
    private GraveSpot spot;
    private final float yaw;
    final List<GraveItem> items = new ArrayList<>();
    long experience;
    /** Its owner has not been told about it yet: they are still dead. */
    boolean news;
    /** Who waits for its owner, if whoever killed them does. */
    @Nullable
    Component foe;
    /** Not saved: its owner is touching it, and when to try again to give back what did not fit. */
    boolean touched;
    long tryAgainAt;

    Grave(UUID id, GraveSpot spot, float yaw) {
        this.id = id;
        this.spot = spot;
        this.yaw = yaw;
    }

    public UUID id() {
        return id;
    }

    public GraveSpot spot() {
        return spot;
    }

    void moveTo(GraveSpot to) {
        spot = to;
    }

    /** Degrees, as an entity's. */
    public float yaw() {
        return yaw;
    }

    boolean isEmpty() {
        return items.isEmpty() && experience <= 0;
    }

    /** Only holds things nobody can read now: kept, but there is nothing to go there for. */
    boolean dormant() {
        return experience <= 0 && !items.isEmpty() && items.stream().noneMatch(GraveItem::readable);
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("dimension", spot.dimension().location().toString());
        tag.putDouble("x", spot.at().x);
        tag.putDouble("y", spot.at().y);
        tag.putDouble("z", spot.at().z);
        tag.putBoolean("floating", spot.floating());
        tag.putFloat("yaw", yaw);
        tag.putLong("experience", experience);
        tag.putBoolean("news", news);
        if (foe != null) {
            ComponentSerialization.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), foe)
                    .ifSuccess(t -> tag.put("foe", t));
        }
        ListTag list = new ListTag();
        for (GraveItem item : items) {
            list.add(item.save(registries));
        }
        tag.put("items", list);
        return tag;
    }

    /** Null when not even its place can be read. */
    @Nullable
    static Grave load(CompoundTag tag, HolderLookup.Provider registries) {
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dimension"));
        Vec3 at = new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
        if (dimension == null || dimension.getPath().isEmpty()
                || !Double.isFinite(at.x + at.y + at.z)) {
            return null;
        }
        Grave grave = new Grave(tag.hasUUID("id") ? tag.getUUID("id") : UUID.randomUUID(),
                new GraveSpot(ResourceKey.create(Registries.DIMENSION, dimension), at, tag.getBoolean("floating")),
                tag.getFloat("yaw"));
        grave.experience = Math.max(0, tag.getLong("experience"));
        grave.news = tag.getBoolean("news");
        if (tag.contains("foe")) {
            DataResult<Component> foe = ComponentSerialization.CODEC.parse(
                    registries.createSerializationContext(NbtOps.INSTANCE), tag.get("foe"));
            grave.foe = foe.result().orElse(null);
        }
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            grave.items.add(GraveItem.load(list.getCompound(i), registries));
        }
        return grave;
    }

    void write(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeResourceKey(spot.dimension());
        buf.writeVec3(spot.at());
        buf.writeBoolean(spot.floating());
        buf.writeFloat(yaw);
    }

    static Grave read(RegistryFriendlyByteBuf buf) {
        return new Grave(buf.readUUID(), new GraveSpot(buf.readResourceKey(Registries.DIMENSION), buf.readVec3(),
                buf.readBoolean()), buf.readFloat());
    }
}
