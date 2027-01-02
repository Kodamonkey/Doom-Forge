package dev.doomforge.lesson.core;

import java.util.ArrayDeque;
import java.util.Deque;

/** The last guards of somebody, and whether each was there in time. */
public final class GuardLog {
    private static final int LAST = 10;
    private static final int BAD = 8;

    private final Deque<Boolean> guards = new ArrayDeque<>();

    public void add(boolean inTime) {
        guards.addLast(inTime);
        if (guards.size() > LAST) guards.removeFirst();
    }

    /** Nearly all of them came at the wrong time. */
    public boolean bad() { return guards.size() == LAST && guards.stream().filter(good -> !good).count() >= BAD; }

    public void clear() { guards.clear(); }
}
