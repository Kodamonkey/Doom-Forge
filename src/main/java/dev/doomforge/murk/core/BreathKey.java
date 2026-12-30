package dev.doomforge.murk.core;

/** What one key asks for: a tap blows, keeping it down holds the breath. Once per tick. */
public final class BreathKey {
    public enum Action { NONE, HOLD, LET_GO, BLOW }

    /** Down for this many ticks, it is no tap any more. */
    public static final int HOLDS = 5;

    private int ticks;

    /** @param clicked it has been pressed since the last tick, although it may be up again */
    public Action tick(boolean down, boolean clicked) {
        if (down) {
            return ++ticks == HOLDS ? Action.HOLD : Action.NONE;
        }
        Action end = ticks >= HOLDS ? Action.LET_GO : ticks > 0 || clicked ? Action.BLOW : Action.NONE;
        ticks = 0;
        return end;
    }

    /** Something else takes the keyboard: that is no tap. */
    public Action drop() {
        Action end = ticks >= HOLDS ? Action.LET_GO : Action.NONE;
        ticks = 0;
        return end;
    }
}
