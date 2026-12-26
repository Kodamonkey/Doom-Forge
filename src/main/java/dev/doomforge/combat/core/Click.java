package dev.doomforge.combat.core;

import java.util.Set;

/**
 * With the new core, what the attack button gives on the player's own side now.
 *
 * @param strike   the strike it gives by itself, which is what the server is told of a press
 * @param critical somebody open turns it into a critical. That one is asked for with {@link ComboState#awaitCritical}
 *                 and the server is told when it starts, never before: until then the click is only its strike
 */
public record Click(StrikeChoice.Strike strike, boolean critical) {
    public static Click of(StrikeChoice.Facts facts) {
        boolean critical = StrikeChoice.choose(facts).move() == Move.CRITICAL;
        facts.open = false;
        return new Click(StrikeChoice.choose(facts), critical);
    }

    /** The button goes down. True if the server has to be told: a critical that comes out at once keeps no strike behind it. */
    public boolean press(ComboState combo, long now, int seq, Set<ComboFlag> flags, MoveTable table, ComboTuning t) {
        if (critical && combo.ready(now, flags)) return false;
        if (combo.press(now, seq, StrikeOrder.of(strike.move()), flags, table, t, false) != PressResult.IGNORED) return true;
        combo.choose(strike.move()); // It only repeats the one that waits, which can still turn into another strike.
        return false;
    }
}
