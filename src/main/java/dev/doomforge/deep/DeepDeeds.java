package dev.doomforge.deep;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** What a player has done in the Deep Forge: how many times they won, and where they came down from. */
public final class DeepDeeds {
    private static final String VICTORIES = "victories";
    private static final String OWED = "owed";
    private static final String FROM = "from";

    private int victories;
    /** They won and the game stopped before the ending gave them what is theirs. */
    private boolean owed;
    @Nullable
    private ResourceKey<Level> fromLevel;
    private Vec3 from = Vec3.ZERO;
    private float fromYaw;

    public int victories() {
        return victories;
    }

    boolean owed() {
        return owed;
    }

    void won() {
        victories++;
        owed = true;
    }

    void paid() {
        owed = false;
    }

    void cameFrom(ServerPlayer player) {
        fromLevel = player.level().dimension();
        from = player.position();
        fromYaw = player.getYRot();
    }

    @Nullable
    ResourceKey<Level> fromLevel() {
        return fromLevel;
    }

    Vec3 from() {
        return from;
    }

    float fromYaw() {
        return fromYaw;
    }

    /** Anything that cannot be read counts as never written. */
    static DeepDeeds read(CompoundTag tag) {
        DeepDeeds deeds = new DeepDeeds();
        deeds.victories = Math.max(0, tag.getInt(VICTORIES));
        deeds.owed = tag.getBoolean(OWED);
        if (tag.contains(FROM, Tag.TAG_COMPOUND)) {
            CompoundTag from = tag.getCompound(FROM);
            ResourceLocation level = ResourceLocation.tryParse(from.getString("level"));
            Vec3 at = new Vec3(from.getDouble("x"), from.getDouble("y"), from.getDouble("z"));
            if (level != null && !level.getPath().isEmpty() && Double.isFinite(at.lengthSqr())) {
                deeds.fromLevel = ResourceKey.create(Registries.DIMENSION, level);
                deeds.from = at;
                deeds.fromYaw = from.getFloat("yaw");
            }
        }
        return deeds;
    }

    CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(VICTORIES, victories);
        tag.putBoolean(OWED, owed);
        if (fromLevel != null) {
            CompoundTag at = new CompoundTag();
            at.putString("level", fromLevel.location().toString());
            at.putDouble("x", from.x);
            at.putDouble("y", from.y);
            at.putDouble("z", from.z);
            at.putFloat("yaw", fromYaw);
            tag.put(FROM, at);
        }
        return tag;
    }
}
