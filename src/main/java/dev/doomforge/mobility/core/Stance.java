package dev.doomforge.mobility.core;

/**
 * How the feet hold a player, besides standing, walking and falling. Synchronized by its position: new ones go at the end.
 * Not to be confused with the one of the rivals, {@code rival.core.Stance}: no file imports both.
 */
public enum Stance {
    /** On the ground or in the air, as Minecraft has it. */
    NONE,
    GLIDE,
    /** Hanging from a ledge. */
    LEDGE,
    /** From the ledge to the top. */
    CLIMB_UP,
    /** Over something low, without stopping. */
    VAULT,
    SLIDE,
    ROLL,
    /** Running along a wall that is on the player's left. */
    WALL_LEFT,
    WALL_RIGHT,
    /** Flying on the ember chain. */
    CHAIN,
    /** Falling weapon first. */
    PLUNGE,
    /** Getting up from it. */
    PLUNGE_LANDING;

    private static final Stance[] ALL = values();

    /** The one in this position, or {@link #NONE} if there is no such thing. */
    public static Stance byId(int id) { return id >= 0 && id < ALL.length ? ALL[id] : NONE; }
}
