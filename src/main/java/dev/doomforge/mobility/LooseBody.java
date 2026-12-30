package dev.doomforge.mobility;

import dev.doomforge.config.ParkourConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.core.Ledge;
import dev.doomforge.mobility.core.LedgeMotion;
import dev.doomforge.mobility.core.LedgeSearch;
import dev.doomforge.mobility.core.Parkour;
import dev.doomforge.mobility.core.SmoothZones;
import dev.doomforge.mobility.core.Solids;
import dev.doomforge.mobility.core.Wall;
import dev.doomforge.place.Places;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** What hanging from edges and going over low walls need from the world. The same on both sides. */
public final class LooseBody {
    /** The server looks this much further along the wall for an edge that a player says they hold. */
    private static final double NEAR = 1;

    private LooseBody() {
    }

    /** Whether they have learnt it and it works where they are. The dead hold on to nothing. */
    public static boolean works(Player player) {
        return ServerConfig.newCore() && player.isAlive() && Gifts.has(player, Gift.LOOSE_BODY)
                && (ParkourConfig.world() == Parkour.ALL || Places.is(player.level()));
    }

    /** The blocks, and never the creatures: nobody hangs from those. */
    public static Solids blocks(Player player) {
        return (x0, y0, z0, x1, y1, z1) -> {
            List<Solids.Solid> all = new ArrayList<>();
            new BlockCollisions<>(player.level(), player, new AABB(x0, y0, z0, x1, y1, z1), false, (pos, shape) -> {
                boolean firm = firm(player.level().getBlockState(pos));
                for (AABB part : shape.toAabbs()) {
                    Solids.Solid solid = new Solids.Solid(part.minX, part.minY, part.minZ, part.maxX, part.maxY, part.maxZ, firm);
                    if (solid.meets(x0, y0, z0, x1, y1, z1)) {
                        all.add(solid);
                    }
                }
                return pos;
            }).forEachRemaining(pos -> { });
            return all;
        };
    }

    private static boolean firm(BlockState state) {
        return !state.is(BlockTags.WALLS) && !state.is(BlockTags.FENCES) && !state.is(BlockTags.FENCE_GATES)
                && !(state.getBlock() instanceof IronBarsBlock);
    }

    public static boolean smooth(Player player, Ledge ledge) {
        SmoothZones zones = player.getData(MobilityAttachments.SMOOTH);
        return zones != SmoothZones.NONE && zones.smooth(across(player, ledge, true), ledge.top(), across(player, ledge, false));
    }

    private static double across(Player player, Ledge ledge, boolean x) {
        return (x ? ledge.wall().nx() : ledge.wall().nz()) != 0 ? ledge.face() : x ? player.getX() : player.getZ();
    }

    /** Whether the edge that somebody holds is still there for them, seen from the server. */
    public static boolean stillHolds(Player player, Ledge ledge) {
        double off = (ledge.wall().nx() != 0 ? player.getX() : player.getZ()) - ledge.face();
        return Math.abs(off) <= NEAR && Math.abs(player.getY() + LedgeMotion.HANG_BELOW - ledge.top()) <= NEAR
                && LedgeSearch.holds(blocks(player), ledge, player.getX(), player.getZ());
    }

    /** The block that the hands are on. */
    public static BlockPos block(Player player, Wall wall, double top) {
        double in = 0.3 + 0.2;
        return BlockPos.containing(player.getX() - wall.nx() * in, top - 0.05, player.getZ() - wall.nz() * in);
    }

    // How it is heard. On the player's own client, for them; on the server, for everybody else.

    /** The hands on the stone. */
    public static void soundOfGrab(Player player, BlockPos pos) {
        play(player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.5F, 1);
        soundOfTouch(player, pos);
    }

    /** A hand or a foot on it. */
    public static void soundOfTouch(Player player, BlockPos pos) {
        BlockState block = player.level().getBlockState(pos);
        if (!block.isAir()) {
            SoundType type = block.getSoundType(player.level(), pos, player);
            play(player, type.getHitSound(), 0.4F * type.getVolume(), 0.9F * type.getPitch());
        }
    }

    private static void play(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }
}
