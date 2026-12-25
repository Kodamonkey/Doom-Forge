package dev.doomforge.combat.core;

/**
 * What a press asks for. The client sends to the server what it made of its own, because the server's longer
 * windows could otherwise turn it into something else.
 *
 * @param place the furthest it may get in the combo, from 0
 * @param timed it may count as pressed on the beat
 */
public record StrikeOrder(Move move, int place, boolean timed) {
    private static final int ANY = Integer.MAX_VALUE;

    /** A press that whoever receives it judges alone. */
    public static StrikeOrder of(Move move) { return new StrikeOrder(move, ANY, true); }

    StrikeOrder as(Move other) { return new StrikeOrder(other, place, timed); }
}
