package dev.doomforge.combat.core;

/**
 * When an action comes out of what the player is doing. Asked for earlier it is kept until then, unless it is lost.
 *
 * @param ticks after that moment
 */
public record Cut(After after, int ticks) {
    public enum After {
        /** What the player is doing began. */
        START,
        /** It made contact. */
        CONTACT,
        /** The next strike of the combo would come: on the link if the press was on the beat, else at the end. */
        NEXT,
        /** It is over. */
        END,
        /** The press does nothing. */
        NEVER
    }

    public boolean lost() { return after == After.NEVER; }

    public boolean atOnce() { return after == After.START && ticks == 0; }

    /** Ticks after it began from which the action comes out; not for one that is {@link #lost}. */
    public int from(int contact, int next, int end) {
        return ticks + switch (after) {
            case START -> 0;
            case CONTACT -> contact;
            case NEXT -> next;
            case END -> end;
            case NEVER -> throw new IllegalStateException("a lost press never comes out");
        };
    }

    /** The same while a strike is in progress. */
    public int from(MoveSpec strike, boolean timed) {
        return from(strike.windup(), timed ? strike.link() : strike.duration(), strike.duration());
    }
}
