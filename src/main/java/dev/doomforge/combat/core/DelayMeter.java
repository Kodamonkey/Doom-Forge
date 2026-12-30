package dev.doomforge.combat.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How long what one player is told takes to come back answered, by the clock of the server alone: nobody says what
 * their own delay is. The latency that Minecraft keeps is renewed every fifteen seconds, and is no use here.
 */
public final class DelayMeter {
    /** Whoever pretends to be far away gets this much and no more. */
    public static final int AT_MOST = 4;
    /** Not the number of any question. */
    public static final int NOTHING = 0;
    private static final int ASKS_EVERY = 10;
    private static final int MOVES_EVERY = 20;
    /** Older questions are forgotten: whoever never answers must not fill the memory. */
    private static final int WAITING_AT_MOST = 32;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private final Map<Integer, Long> asked = new LinkedHashMap<>();
    private final LastFew trips = new LastFew();
    private int numbers;
    private long askedAt = NEVER;
    private long movedAt = NEVER;
    private long answered = NEVER;
    private int ticks;

    /** Every tick: the number of the question to send now, or {@link #NOTHING}. */
    public int ask(long now) {
        if (now - askedAt < ASKS_EVERY) return NOTHING;
        askedAt = now;
        asked.put(++numbers, now);
        if (asked.size() > WAITING_AT_MOST) asked.remove(asked.keySet().iterator().next());
        return numbers;
    }

    /** An answer has come. False if nobody had asked, or it had been answered already. */
    public boolean heard(int number, long now) {
        Long since = asked.remove(number);
        if (since == null) return false;
        trips.add(now - since);
        answered = since;
        return true;
    }

    /** When the question was asked that was the last to be answered. */
    public long answered() { return answered; }

    /** Every tick. It moves little by little, or blows would wait differently each time. */
    public void tick(long now) {
        int wanted = Math.min(trip(), AT_MOST);
        if (ticks != wanted && now - movedAt >= MOVES_EVERY) {
            ticks += Integer.signum(wanted - ticks);
            movedAt = now;
        }
    }

    /** Ticks that this player is waited for, from 0 to {@link #AT_MOST}. */
    public int ticks() { return ticks; }

    /** Ticks there and back as they are measured now, without a limit. */
    public int trip() { return trips.isEmpty() ? 0 : (int) Math.clamp(trips.middle(), 0, Integer.MAX_VALUE); }
}
