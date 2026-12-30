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
    enum Move { GUARD, DASH, ROLL }

    private static final int HOLDS = 8;

    private static int foe = -1;
    private static int early;
    private static Move move;
    private static int since;
    /** Only to this blow; empty for the first one there is. */
    private static String blow = "";

    private Reflex() {
    }

    /** @param early 0 for the very tick in which it is seen to land, 1 for the one before; -1 is too late */
    static void to(int foe, Move move, int early) {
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

    /** The beginning of each tick, before the keys are read. */
    static void tick(Playtest t) {
        if (foe < 0 || t.player() == null) {
            return;
        }
        Options keys = t.mc.options;
        KeyMapping way = move == Move.ROLL ? keys.keyRight : keys.keyDown;
        if (since >= 0) {
            if (++since == 2 && move != Move.GUARD) {
                t.release(way);
            }
            if (since == HOLDS) {
                t.release(keys.keyUse);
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
            case ROLL -> {
                t.press(way);
                t.tap(keys.keyShift);
            }
        }
    }
}
