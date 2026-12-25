package dev.doomforge.combat.core;

import java.util.EnumSet;
import java.util.Set;

/**
 * One player's guard on one side: the button, the parry window that a press opens and the stance. Not
 * thread-safe. A press parries for a few ticks at once; the guard proper takes a moment to be up.
 */
public final class GuardState {
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** With any of these there is neither guard nor parry. */
    private static final Set<ComboFlag> BUSY = EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE,
            ComboFlag.USING_ITEM, ComboFlag.HOLDING_SPELL, ComboFlag.LOCKED);

    private boolean held;
    private long pressedAt = NEVER;
    /** The press whose window may still parry, or NEVER. */
    private long windowFrom = NEVER;
    /** The last press parried something. */
    private boolean parried;
    private long stanceSince = NEVER;
    private long brokenUntil = NEVER;

    /** Whether anything but a dash or the player's own hit keeps the guard down. */
    public static boolean busy(Set<ComboFlag> flags, GuardTuning t) {
        return !t.enabled() || flags.stream().anyMatch(BUSY::contains);
    }

    /** A new press of the button, by someone who is not {@link #busy}. True if it can parry. */
    public boolean press(long now, GuardTuning t, boolean server) {
        held = true;
        if (broken(now)) return false;
        boolean opens = now - pressedAt >= t.wait(parried, server);
        pressedAt = now;
        parried = false;
        windowFrom = opens ? now : NEVER;
        return opens;
    }

    /** The button is down or up, without a new press: a guard that comes back never parries. */
    public void hold(boolean down) { held = down; }

    public boolean held() { return held; }

    /**
     * Raises or lowers the stance. Call every tick and before judging a blow.
     *
     * @param striking a hit of the player's own is in progress; its start already ends the window
     */
    public void update(long now, Set<ComboFlag> flags, boolean striking, GuardTuning t) {
        boolean busy = busy(flags, t);
        if (busy || striking) windowFrom = NEVER;
        if (!held || busy || striking || broken(now) || flags.contains(ComboFlag.DASHING)) {
            stanceSince = NEVER;
        } else if (stanceSince == NEVER) {
            stanceSince = now;
        }
    }

    /** The arms are up, or on their way: no running and no stamina coming back. */
    public boolean stance() { return stanceSince != NEVER; }

    /** The guard stops blows. */
    public boolean up(long now, GuardTuning t) { return stance() && now - stanceSince >= t.raiseTicks(); }

    /** A blow that arrives now is parried. */
    public boolean parries(long now, int parryTicks) {
        return windowFrom != NEVER && now >= windowFrom && now - windowFrom <= parryTicks;
    }

    /** It parried a blow. The window stays open for whatever else arrives in it. */
    public void markParried() { parried = true; }

    /** No cover for this long, whatever the button does. */
    public void breakFor(long now, int ticks) {
        brokenUntil = Math.max(brokenUntil, now + ticks);
        stanceSince = NEVER;
        windowFrom = NEVER;
    }

    public boolean broken(long now) { return now < brokenUntil; }

    /** Ticks left without cover. */
    public int brokenTicks(long now) { return (int) Math.max(0, brokenUntil - now); }
}
