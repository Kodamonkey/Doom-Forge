package dev.doomforge.progress.core;

/** Every forge has a name of its own, made of two words that its place in the world picks. */
public record ForgeName(int who, int how) {
    /** Words of each kind in the language files: {@code forge.doomforge.who.0} and so on. */
    public static final int WORDS = 16;

    public static ForgeName at(int x, int y, int z) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ y * 0x165667B19E3779F9L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return new ForgeName((int) Math.floorMod(h, (long) WORDS), (int) Math.floorMod(h >>> 20, (long) WORDS));
    }
}
