package dev.doomforge.combat.core;

/**
 * On the player's own side: what the last parry still gives. A blow that is about to land on a guard that will parry it
 * is as good as parried, so that the click that follows is answered at once, before the server says so. One per player.
 */
public final class ParryGuess {
    /** Instead of the id of whoever is open. */
    public static final int NOBODY = -1;
    /** How long the news are waited for. */
    static final int WAITS = 16;
    /** The news of a parry and those of its opening do not always come in the same tick. */
    private static final int SAID_LATER = 1;

    private boolean parried;
    private boolean guessed;
    private boolean spent;
    private boolean settled;
    private int foe = NOBODY;
    private long at;
    private boolean opens;

    /** @param opens a parry leaves this one open, as far as is known */
    public void guess(long now, int foe, boolean opens) {
        set(now, foe, opens);
        guessed = true;
    }

    /** The server says so. */
    public void heard(long now, int foe, boolean opens) {
        boolean used = guessed && this.foe == foe && now - at <= WAITS && spent;
        set(now, foe, opens);
        spent = used;
    }

    private void set(long now, int foe, boolean opens) {
        parried = true;
        guessed = false;
        spent = false;
        settled = false;
        this.foe = foe;
        at = now;
        this.opens = opens;
    }

    /** Every tick. @param open whoever was parried is seen open, which once there has been time for it is what counts */
    public void look(long now, boolean open) {
        if (settled || guessed || now - at <= SAID_LATER) return;
        settled = true;
        opens = open;
    }

    /** That blow was no parry: the player was hurt, or only covered. */
    public void wrong() {
        if (guessed) parried = false;
        guessed = false;
    }

    /** Its strike has come out. */
    public void spend() { spent = true; }

    /** Whoever was parried last. */
    public int foe() { return foe; }

    /** For {@link StrikeChoice.Facts#sinceParry}: only of a parry that opens nobody. */
    public int since(long now) { return parried && !spent && !opens ? (int) Math.max(0, now - at) : StrikeWindow.NEVER; }

    /** Whom it has opened, as long as they cannot be seen open yet. */
    public int open(long now) {
        return parried && !spent && !settled && opens && now - at <= (guessed ? WAITS : SAID_LATER) ? foe : NOBODY;
    }
}
