package dev.doomforge.murk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Where the fog is. The same answer on both sides. */
public final class Murk {
    /** Who keeps a place clear. A heart is for ever; the others last while their block stands. */
    public enum Clearing { FORGE, LANTERN, HEART }

    private Murk() {
    }

    /** From 0, none, to 1, the thickest. Clearings and the ending are already taken into account. */
    public static double at(Level level, double x, double y, double z) {
        return 0;
    }

    public static void clear(ServerLevel level, BlockPos center, int radius, Clearing kind) {
    }

    public static void restore(ServerLevel level, BlockPos center) {
    }

    /** The last smith has fallen: the fog of this world no longer hurts and shines like gold. */
    public static void turnGolden(MinecraftServer server) {
    }

    public static boolean golden(Level level) {
        return false;
    }
}
