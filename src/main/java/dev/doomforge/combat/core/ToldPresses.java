package dev.doomforge.combat.core;

import java.util.ArrayList;
import java.util.List;

/**
 * On the server, with the new core: what the player said of the presses that were taken and are no strike yet. One waits
 * for its turn and another may wait behind it ({@link ComboState#press}).
 */
public final class ToldPresses {
    /** One that waits, one behind it and one that has just been taken. The older ones never became a strike. */
    private static final int MOST = 3;
    private static final int NOBODY = -1;

    private final List<Told> all = new ArrayList<>();

    private record Told(int seq, StrikeOrder order, long tick, int offset, int row, int foe) {}

    /** The strike that a press gave here, for a player who saw another one. */
    public record Correction(int seq, int row, Move move, int place, long tick) {}

    /**
     * @param tick   when it was, by the player's own clock
     * @param offset see {@link StrikeChoice#offset}
     * @param row    the row of the list of strikes that holds for it
     */
    public void add(int seq, StrikeOrder order, long tick, int offset, int row) { add(seq, order, tick, offset, row, NOBODY); }

    /** @param foe whom it is for, by entity number */
    public void add(int seq, StrikeOrder order, long tick, int offset, int row, int foe) {
        all.add(new Told(seq, order, tick, offset, row, foe));
        if (all.size() > MOST) all.remove(0);
    }

    /** How far that player's count of the feet was from ours, or 0. */
    public int offset(int seq) { return all.stream().filter(t -> t.seq == seq).mapToInt(Told::offset).findFirst().orElse(0); }

    /** What the player said it was, or null if it is none of these. */
    public Move move(int seq) { return all.stream().filter(t -> t.seq == seq).map(t -> t.order.move()).findFirst().orElse(null); }

    /** Whom it is for, or -1. */
    public int foe(int seq) { return all.stream().filter(t -> t.seq == seq).mapToInt(Told::foe).findFirst().orElse(NOBODY); }

    /** Another row holds for it now, while it waits. */
    public void row(int seq, int row) { all.replaceAll(t -> t.seq == seq ? new Told(seq, t.order, t.tick, t.offset, row, t.foe) : t); }

    /**
     * A press became this strike. It is forgotten.
     *
     * @param kept it had to wait: what they said when they pressed may not be what it became there, so they are told anyway,
     *             and pay no attention if it is the same
     * @return what the player has to be told, or null
     */
    public Correction became(int seq, Move move, int place, boolean kept) {
        Told told = all.stream().filter(t -> t.seq == seq).findFirst().orElse(null);
        all.remove(told);
        if (told == null || !kept && move == told.order.move() && place == told.order.place()) return null;
        return new Correction(seq, told.row, move, place, told.tick);
    }

    int size() { return all.size(); }
}
