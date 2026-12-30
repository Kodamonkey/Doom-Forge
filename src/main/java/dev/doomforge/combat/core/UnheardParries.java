package dev.doomforge.combat.core;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * With the new core, on the server: the parries that the player's own side has not heard of yet. Only the server knows
 * that a blow was parried, and until the news arrives the player keeps on waiting there with a click in hand. If what the
 * parry gives counted here before, that click would come out only on the server. So both the free hands and the counter
 * count from when the player's own side says that it knows, which is before anything it does with them.
 *
 * <p>Not thread-safe; one per player.
 */
public final class UnheardParries {
    /** More than fit in the farthest connection. Whoever never answers does not fill the memory. */
    static final int MOST = 32;

    private final Deque<One> waiting = new ArrayDeque<>();
    private int last;

    /**
     * @param number  what the player's own side answers with
     * @param at      when the blow was parried
     * @param by      whoever gave it
     * @param started the number of the last strike or form that had begun here by then, for the player's own side
     * @param begun   how many had begun here by then: the numbers are chosen by the player's own side, and it may lie
     */
    public record One(int number, long at, int by, int started, int begun, int stops) {}

    /** A blow of {@code by} is parried now. */
    public One add(long now, int by, int started, int begun, ComboState combo) {
        One one = new One(++last, now, by, started, begun, combo.stops());
        waiting.add(one);
        if (waiting.size() > MOST) waiting.remove();
        return one;
    }

    /** The last one that waits, or 0. */
    public int newest() { return waiting.isEmpty() ? 0 : waiting.peekLast().number; }

    /**
     * The player's own side says that it has heard of that one. The hands are only forgiven what they owed when the blow
     * was parried: whoever keeps the answer for later is forgiven nothing newer.
     *
     * @param begun how many strikes and forms have begun here by now
     * @return that parry, or empty if there is no such one to hear of
     */
    public Optional<One> heard(int number, long now, int begun, ComboState combo) {
        One one = null;
        while (!waiting.isEmpty() && waiting.peek().number <= number) one = waiting.remove();
        if (one == null || one.number != number) return Optional.empty();
        if (begun == one.begun && combo.stops() == one.stops) combo.parried(now);
        return Optional.of(one);
    }

    /**
     * On the player's own side: the next strike may come at once, unless the hands have begun something else since the
     * parry. What that one owes is its own.
     *
     * @param known   {@link One#started}
     * @param started {@link StrikesBegun#last} by now
     */
    public static void frees(long now, int known, int started, ComboState combo) {
        if (started <= known) combo.parried(now);
    }
}
