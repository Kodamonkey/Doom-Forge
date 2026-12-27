package dev.doomforge.guide.core;

/** Where vesperite is found. The world's own files are not sent to clients, so a test keeps these equal to them. */
public final class OreDepth {
    public static final int TOP = 16;
    public static final int BOTTOM = -64;
    /** Half way, where there is most of it. */
    public static final int BEST = (TOP + BOTTOM) / 2;

    private OreDepth() {
    }
}
