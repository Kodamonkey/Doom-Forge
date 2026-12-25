package dev.doomforge.ruin.foundry.core;

/** What there is under the chimney. */
public enum RoomKind {
    /** The building on the surface and the stair around its chimney, down to the upper floor. */
    ENTRANCE(1, 1, false, false),
    /** Where the metal ran: channels, moulds and pillars. Several ways lead out of it. */
    GALLERY(1, 1, true, false),
    BARRACKS(1, 1, true, true),
    /** A long corridor crossed by fire. */
    JETS(1, 2, false, false),
    /** Moulds hanging over a hole. */
    PIT(1, 2, false, false),
    TREASURE(1, 1, false, true),
    /** The forge to rest at before the guardian. */
    CHAPEL(1, 1, false, false),
    CRUCIBLE(1, 1, false, true),
    /** From the upper floor to the lower one. */
    STAIRS(1, 1, true, false),
    /** In front of the great door. */
    VESTIBULE(1, 1, false, false),
    HALL(3, 2, false, true);

    /** In cells, seen from its entrance. */
    public final int width;
    public final int depth;
    /** Side rooms can open from it. */
    public final boolean branches;
    /** It holds something worth the walk, so nothing else has to follow it. */
    public final boolean rewards;

    RoomKind(int width, int depth, boolean branches, boolean rewards) {
        this.width = width;
        this.depth = depth;
        this.branches = branches;
        this.rewards = rewards;
    }

    /** One way in and one way out, in front of each other. */
    public boolean straight() {
        return this == JETS || this == PIT || this == VESTIBULE;
    }
}
