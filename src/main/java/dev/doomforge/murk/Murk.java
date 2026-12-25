package dev.doomforge.murk;

import dev.doomforge.config.MurkConfig;
import dev.doomforge.murk.core.BreathTuning;
import dev.doomforge.murk.core.Clearings.Spot;
import dev.doomforge.murk.core.Mist;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Where the fog is. The same answer on both sides. Cheap enough to ask every tick, and it never loads a chunk. */
public final class Murk {
    /** From this thickness on, somebody is inside: it takes their breath. */
    public static final double INSIDE = 0.5;

    /** Who keeps a place clear. A heart is for ever; the others last while their block stands. */
    public enum Clearing { FORGE, LANTERN, HEART }

    private Murk() {
    }

    /**
     * The fog that does harm, from 0, none, to 1, the thickest. Clearings and the ending are already taken
     * into account: once golden, 0 everywhere.
     */
    public static double at(Level level, double x, double y, double z) {
        return golden(level) ? 0 : veil(level, x, y, z);
    }

    public static boolean inside(Level level, Vec3 at) {
        return at(level, at.x, at.y, at.z) >= INSIDE;
    }

    /** The fog there is to see, golden or not. */
    public static double veil(Level level, double x, double y, double z) {
        return exists(level) ? level.getData(MurkAttachments.VIEW).at(x, y, z) : 0;
    }

    /** What a map shows: how thick it is where it is thickest over this column, golden or not. */
    public static double over(Level level, double x, double z) {
        if (!exists(level)) {
            return 0;
        }
        MurkView view = level.getData(MurkAttachments.VIEW);
        Mist mist = view.mist();
        double cover = mist == null ? 0 : mist.cover(x, z);
        return cover == 0 ? 0
                : cover * view.clearings().left(x, (mist.floor() + mist.ceiling(x, z, cover)) / 2, z);
    }

    /** Whether this level can have any fog now. */
    public static boolean exists(Level level) {
        return level.dimension() == Level.OVERWORLD && level.getDifficulty() != Difficulty.PEACEFUL
                && level.getData(MurkAttachments.VIEW).enabled();
    }

    /** How long a breath lasts, in any level. */
    public static BreathTuning breath(Level level) {
        return level.getData(MurkAttachments.VIEW).breath();
    }

    /**
     * For structures, from any thread: how much fog the world was made with over this column. Clearings do
     * not count. 0 while a new world has no spawn: what is made to look for one is next to it.
     */
    public static double born(int x, int z) {
        Mist field = MurkWorld.field();
        return field == null || !MurkConfig.enabled() ? 0 : field.cover(x + 0.5, z + 0.5);
    }

    /** The same at one height: how thick the fog this world was made with is at this point. */
    public static double born(int x, int y, int z) {
        Mist field = MurkWorld.field();
        return field == null || !MurkConfig.enabled() ? 0 : field.at(x + 0.5, y + 0.5, z + 0.5);
    }

    /** Keeps a ball around {@code center} clear, also while it is not loaded. Again on the same place, it changes. */
    public static void clear(ServerLevel level, BlockPos center, int radius, Clearing kind) {
        if (level.dimension() == Level.OVERWORLD && radius > 0) {
            MurkWorld.change(level.getServer(), data -> data.add(new Spot(center.getX(), center.getY(), center.getZ(),
                    radius, kind == Clearing.HEART)));
        }
    }

    /** The block that kept this place clear is gone. What a heart cleared stays clear. */
    public static void restore(ServerLevel level, BlockPos center) {
        if (level.dimension() == Level.OVERWORLD) {
            MurkWorld.change(level.getServer(), data -> data.remove(center));
        }
    }

    /** Whether a heart was broken at most this far from here, in each axis. */
    public static boolean healedNear(Level level, BlockPos place, int blocks) {
        return level.getData(MurkAttachments.VIEW).clearings().spots().stream().anyMatch(s -> s.lasting()
                && Math.max(Math.abs(s.x() - place.getX()), Math.abs(s.z() - place.getZ())) <= blocks);
    }

    /** The last smith has fallen: the fog of this world no longer hurts and shines like gold. */
    public static void turnGolden(MinecraftServer server) {
        MurkWorld.change(server, data -> data.setGolden(true));
    }

    public static boolean golden(Level level) {
        return level.getData(MurkAttachments.VIEW).golden();
    }
}
