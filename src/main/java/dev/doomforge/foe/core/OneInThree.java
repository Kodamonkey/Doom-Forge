package dev.doomforge.foe.core;

import java.util.function.BooleanSupplier;

/** Which strikes of an enemy are the odd one: one in every three, never the first of them. */
public final class OneInThree {
    private static final int ROUND = 3;

    private final BooleanSupplier coin;
    private int made;
    private int odd;

    public OneInThree(BooleanSupplier coin) {
        this.coin = coin;
        forget();
    }

    /** Whether the next strike is. */
    public boolean next() { return made == odd; }

    /** It has made one. */
    public void made() {
        if (++made == ROUND) forget();
    }

    /** The fight is over: the next one begins from the first. */
    public void forget() {
        made = 0;
        odd = coin.getAsBoolean() ? 1 : 2;
    }
}
