package dev.doomforge.ruin.foundry.core;

import java.util.ArrayList;
import java.util.List;

/** When a mouth of fire warns, when it blows and what it reaches. It follows the clock of the world: there is nothing to save. */
public final class JetCycle {
    /** Four beats, one after another. */
    public static final int BEATS = 4;
    public static final int PERIOD = 80;
    /** Sparks and a glow before the fire. */
    public static final int WARNING = 20;
    public static final int BURST = 16;
    /** The mouths on the walls cross the corridor; those in the floor rise over the head. */
    private static final int ACROSS = 2 * WayRooms.JETS_W + 1;
    private static final int UP = 4;

    public enum Phase { QUIET, WARNING, BURST }

    /** One block of its fire: {@code along} from the mouth, and to its sides. */
    public record Reach(int along, int aside, int other) {
    }

    private JetCycle() {
    }

    /** Tick of its own round. */
    private static int tick(long time, int beat) {
        return (int) Math.floorMod(time - (long) beat * PERIOD / BEATS, (long) PERIOD);
    }

    public static Phase phase(long time, int beat) {
        int tick = tick(time, beat);
        return tick < WARNING ? Phase.WARNING : tick < WARNING + BURST ? Phase.BURST : Phase.QUIET;
    }

    /** From 0 to 1 while it warns, 1 while it burns, 0 the rest: how much its mouth glows. */
    public static float heat(double time, int beat) {
        double tick = time - Math.floor((time - beat * (double) PERIOD / BEATS) / PERIOD) * PERIOD - beat * (double) PERIOD / BEATS;
        if (tick < WARNING) {
            return (float) (tick / WARNING);
        }
        return tick < WARNING + BURST ? 1 : (float) Math.max(0, 1 - (tick - WARNING - BURST + 1) / 12);
    }

    /** The first tick of the warning and of the fire, for their sounds. */
    public static boolean starts(long time, int beat, Phase phase) {
        return phase(time, beat) == phase && phase(time - 1, beat) != phase;
    }

    /** Whether it also burns to its sides. */
    public static List<Reach> reach(boolean up) {
        List<Reach> all = new ArrayList<>();
        for (int along = 1; along <= length(up); along++) {
            if (!up) {
                all.add(new Reach(along, 0, 0));
                continue;
            }
            for (int aside = -1; aside <= 1; aside++) {
                for (int other = -1; other <= 1; other++) {
                    all.add(new Reach(along, aside, other));
                }
            }
        }
        return all;
    }

    public static int length(boolean up) {
        return up ? UP : ACROSS;
    }
}
