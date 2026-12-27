package dev.doomforge.combat.core;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * On the player's own side: the numbers of the strikes and forms that have begun, to tell which of them came after a
 * parry. One that the server refused has never begun there, so it does not count.
 *
 * <p>Not thread-safe; one per player.
 */
public final class StrikesBegun {
    /** More than fit between a strike and the news of it. */
    static final int MOST = 32;

    private final Deque<Integer> numbers = new ArrayDeque<>();

    /** @param seq larger than every one before */
    public void begins(int seq) {
        numbers.add(seq);
        if (numbers.size() > MOST) numbers.remove();
    }

    /** The server did not let that one out, or has cut it. */
    public void refused(int seq) { numbers.remove(seq); }

    /** The last one that counts, or {@link ComboState#NO_PRESS}. */
    public int last() { return numbers.isEmpty() ? ComboState.NO_PRESS : numbers.getLast(); }
}
