package dev.doomforge.playtest;

import dev.doomforge.foe.FoeMove;
import dev.doomforge.mobility.client.MobilityKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.world.entity.LivingEntity;

/**
 * Somebody who answers one blow by what they see on their own screen, so many ticks before it lands there. It lives in
 * the game of whoever answers: in that of the second player no order from the first one would come on time.
 */
final class Reflex {
    /** {@code ROLL} goes to the right and {@code ROLL_UNDER} straight at them, under whatever comes. */
    enum Move { GUARD, DASH, ROLL, ROLL_UNDER }

    private static final int HOLDS = 8;

    private static int foe = -1;
    private static int early;
    /** Ticks from the blow landing to a click; negative for none. */
    private static int click;
    private static Move move;
    /** What they do so many ticks after that click, or null. */
    private static Move next;
    private static int after;
    private static int since;
    /** Only to this blow; empty for the first one there is. */
    private static String blow = "";

    private Reflex() {
    }

    /** @param early 0 for the very tick in which it is seen to land, 1 for the one before; -1 is too late */
    static void to(int foe, Move move, int early) {
        to(foe, move, early, -1);
    }

    /** @param click a click so many ticks after it lands, 0 for that very tick; negative for none */
    static void to(int foe, Move move, int early, int click) {
        Reflex.click = click;
        next = null;
        Reflex.foe = foe;
        Reflex.move = move;
        Reflex.early = early;
        since = -1;
        blow = "";
    }

    /** The same, but it lets everything else go by: its feints, or the blows before this one. */
    static void to(int foe, String blow, Move move, int early) {
        to(foe, move, early);
        Reflex.blow = blow;
    }

    /** After the click of the last {@link #to}: a dash back, or the guard again. */
    static void then(Move next, int after) {
        Reflex.next = next;
        Reflex.after = after;
    }

    /** The beginning of each tick, before the keys are read. */
    static void tick(Playtest t) {
        if (foe < 0 || t.player() == null) {
            return;
        }
        Options keys = t.mc.options;
        KeyMapping way = move == Move.ROLL ? keys.keyRight : move == Move.ROLL_UNDER ? keys.keyUp : keys.keyDown;
        if (since >= 0) {
            if (++since == 2 && move != Move.GUARD) {
                t.release(way);
            }
            boolean clicks = click >= 0 && since == early + click;
            if (clicks) {
                t.tap(keys.keyAttack);
            }
            if (since == HOLDS && next == null || clicks) {
                t.release(keys.keyUse);
            }
            int gone = next == null ? -1 : since - early - click - after;
            if (gone == 0) {
                t.press(next == Move.GUARD ? keys.keyUse : keys.keyDown);
                if (next == Move.DASH) {
                    t.tap(MobilityKeys.DASH);
                }
            } else if (gone == HOLDS) {
                t.release(next == Move.GUARD ? keys.keyUse : keys.keyDown);
            }
            if (since >= Math.max(HOLDS, early + click + (next == null ? 0 : after + HOLDS))) {
                foe = -1;
            }
            return;
        }
        // It has not moved in this tick yet, and what is pressed now counts for it.
        if (!(t.player().level().getEntity(foe) instanceof LivingEntity by) || FoeMove.of(by) == null
                || !blow.isEmpty() && !FoeMove.of(by).id().equals(blow)
                || FoeMove.of(by).windup() - FoeMove.of(by).elapsed(by, 0) - 1 > early) {
            return;
        }
        since = 0;
        switch (move) {
            case GUARD -> t.press(keys.keyUse);
            case DASH -> {
                t.press(way);
                t.tap(MobilityKeys.DASH);
            }
            case ROLL, ROLL_UNDER -> {
                t.press(way);
                t.tap(keys.keyShift);
            }
        }
    }
}
