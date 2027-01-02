package dev.doomforge.lesson.core;

import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;

/** What a step cannot be taught without. The step is left out until it is there. */
public enum Need {
    NONE,
    /** The end of whoever has no posture left. */
    BREAK,
    /** Three blows of one attack, one right after another: of the third delivery. */
    HAMMERING;

    public boolean met() {
        return switch (this) {
            case NONE -> true;
            case BREAK -> MoveTable.SWORD.moves().contains(Move.FINISHER);
            case HAMMERING -> false;
        };
    }
}
