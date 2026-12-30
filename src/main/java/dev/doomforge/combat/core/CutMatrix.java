package dev.doomforge.combat.core;

import static dev.doomforge.combat.core.Cut.After.CONTACT;
import static dev.doomforge.combat.core.Cut.After.END;
import static dev.doomforge.combat.core.Cut.After.NEVER;
import static dev.doomforge.combat.core.Cut.After.NEXT;
import static dev.doomforge.combat.core.Cut.After.START;

/**
 * What cuts what, and when. A strike after a dash or a roll also waits for the debt of the hit they cut, which
 * {@link ComboState} keeps.
 */
public final class CutMatrix {
    /** From this tick of a dash the guard proper may go up; its parry never waits. */
    public static final int STANCE_IN_DASH = 4;

    private static final Cut NOW = new Cut(START, 0);
    private static final Cut LANDED = new Cut(CONTACT, 0);
    private static final Cut NEXT_STRIKE = new Cut(NEXT, 0);
    private static final Cut OVER = new Cut(END, 0);
    private static final Cut LOST = new Cut(NEVER, 0);

    private CutMatrix() {}

    /** What the player wants to do. */
    public enum Action { STRIKE, GUARD, DASH, ROLL, JUMP, SPELL }

    /** What the player is doing, with a cell for each {@link Action} in its order. */
    public enum Doing {
        FREE(NOW, NOW, NOW, NOW, NOW, NOW),
        HIT_WINDUP(NEXT_STRIKE, NOW, NOW, LANDED, NOW, NOW),
        HIT_LANDED(NEXT_STRIKE, NOW, NOW, NOW, NOW, NOW),
        CRITICAL_WINDUP(NEXT_STRIKE, NOW, NOW, LANDED, NOW, NOW),
        CRITICAL_LANDED(NEXT_STRIKE, NOW, NOW, NOW, NOW, NOW),
        GROUND_DASH(at(4), NOW, OVER, OVER, NOW, NOW),
        AIR_DASH(at(4), NOW, OVER, OVER, OVER, NOW),
        /** A dash that dodged a blow just in time. */
        PERFECT_DASH(at(2), NOW, NOW, OVER, NOW, NOW),
        ROLL(at(3), at(2), NOW, at(10), at(2), at(3)),
        SLIDE(at(3), at(2), NOW, LOST, at(3), at(3)),
        /** From an edge. The guard lets go of it; the jump key goes up or off, and the one to roll just drops. */
        HANGING(NOW, NOW, NOW, LOST, NOW, NOW),
        /** What is asked for on the way up comes out on top. */
        CLIMBING(OVER, OVER, OVER, LOST, OVER, OVER),
        /** Over something low: the strikes are those of the air. */
        VAULTING(NOW, NOW, OVER, LOST, OVER, NOW),
        PLUNGE_FALL(OVER, OVER, NOW, LOST, OVER, NOW),
        /** The strike and the jump come later for some: {@link Footwork#holds}. */
        PLUNGE_LANDING(at(5), at(3), at(3), at(3), at(5), NOW),
        GUARD(NOW, NOW, NOW, NOW, NOW, NOW),
        PARRIED(NOW, NOW, NOW, NOW, NOW, NOW),
        /** A strike keeps the charge; the guard lets go of it. */
        CHARGING_BOLT(NOW, NOW, NOW, NOW, NOW, NOW),
        /** Convergence or Farness in the hand. */
        HOLDING_SPELL(OVER, NOW, NOW, NOW, NOW, LOST),
        /** The player's hit bounced off a guard. */
        BOUNCED(afterEnd(6), NOW, NOW, NOW, NOW, NOW),
        /** The player's hit was parried. */
        DEFLECTED(afterEnd(8), afterEnd(8), NOW, afterEnd(8), NOW, NOW),
        GUARD_BROKEN(NOW, OVER, NOW, LOST, NOW, NOW),
        DRINKING(OVER, NOW, NOW, NOW, NOW, OVER);

        private final Cut[] cells;

        Doing(Cut... cells) { this.cells = cells; }
    }

    public static Cut of(Doing doing, Action action) { return doing.cells[action.ordinal()]; }

    private static Cut at(int tick) { return new Cut(START, tick); }

    private static Cut afterEnd(int ticks) { return new Cut(END, ticks); }
}
