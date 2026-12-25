package dev.doomforge.rival;

import dev.doomforge.DoomForge;
import dev.doomforge.grave.GraveSpot;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.WorldSaves;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.ruin.EmberTraps;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What ties a guardian to its place: who wins when it falls, what they take, and where the tombstones go. */
final class Vigil {
    /** Beyond the wall, and above and below the floor, somebody still counts as being in the fight. */
    private static final int MARGIN = 3;
    private static final int HEIGHT = 16;
    private static final String ARENA = "Arena";

    private Vigil() {
    }

    /**
     * It has fallen. Everybody alive in its place wins: the seal, the embers, the victory and, the first time, its
     * weapon. Then nothing more comes out of the trap.
     *
     * @param arena  null for one that never had a place
     * @param winner whoever struck the last blow, wherever they are
     */
    static void fallen(ServerLevel level, LivingEntity guardian, @Nullable Arena arena, EmberSource prize, Seal seal,
            String trophy, @Nullable ServerPlayer winner) {
        for (ServerPlayer player : winners(level, arena, winner)) {
            boolean first = RivalRecord.victories(player, prize) == 0;
            RivalRecord.won(player, prize);
            Progress.award(player, prize);
            Progress.grantSeal(player, seal);
            if (first) {
                leave(level, guardian, player, trophy);
            }
        }
        if (arena != null) {
            EmberTraps.spend(level, arena.trap());
        }
        WorldSaves.soon(level.getServer());
    }

    private static List<ServerPlayer> winners(ServerLevel level, @Nullable Arena arena, @Nullable ServerPlayer winner) {
        List<ServerPlayer> all = new ArrayList<>();
        if (winner != null) {
            all.add(winner);
        }
        if (arena != null) {
            for (ServerPlayer player : level.players()) {
                if (player != winner && player.isAlive() && !player.isSpectator() && holds(arena, player.position())) {
                    all.add(player);
                }
            }
        }
        return all;
    }

    static boolean holds(Arena arena, Vec3 at) {
        Vec3 centre = Vec3.atBottomCenterOf(arena.centre());
        double reach = arena.radius() + MARGIN;
        double x = at.x - centre.x;
        double z = at.z - centre.z;
        return x * x + z * z <= reach * reach && Math.abs(at.y - centre.y) <= HEIGHT;
    }

    /** Where it fell, for that player only, and for as long as they take. */
    private static void leave(ServerLevel level, LivingEntity guardian, ServerPlayer player, String trophy) {
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, trophy)).ifPresent(item -> {
            ItemEntity left = new ItemEntity(level, guardian.getX(), guardian.getY() + 0.8, guardian.getZ(),
                    new ItemStack(item), 0, 0.2, 0);
            left.setTarget(player.getUUID());
            left.setUnlimitedLifetime();
            left.setGlowingTag(true);
            left.setDefaultPickUpDelay();
            level.addFreshEntity(left);
        });
    }

    static void save(CompoundTag tag, @Nullable Arena arena) {
        if (arena != null) {
            Arena.CODEC.encodeStart(NbtOps.INSTANCE, arena).ifSuccess(t -> tag.put(ARENA, t));
        }
    }

    /** One that cannot be read is as if it had never had a place. */
    @Nullable
    static Arena read(CompoundTag tag) {
        return tag.contains(ARENA) ? Arena.CODEC.parse(NbtOps.INSTANCE, tag.get(ARENA)).result().orElse(null) : null;
    }

    /** Outside the door, so that they get their things back before the fight. */
    static GraveSpot grave(ServerLevel level, Arena arena) {
        BlockPos at = arena.entrance();
        boolean floor = !level.getBlockState(at).getCollisionShape(level, at).isEmpty();
        return new GraveSpot(level.dimension(), Vec3.atBottomCenterOf(floor ? at.above() : at), false);
    }
}
