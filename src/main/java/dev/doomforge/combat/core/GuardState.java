package dev.doomforge.combat.core;

import java.util.EnumSet;
import java.util.Set;

/**
 * One player's guard on one side: the button, the parry window that a press opens and the stance. Not
 * thread-safe. A press parries for a few ticks at once; the guard proper takes a moment to be up.
 */
public final class GuardState {
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** A blow this long after the press, at most, is parried perfectly. */
    private static final int PERFECT_TICKS = 2;
    /** The same for the parry of the press after one that parried nothing. */
    private static final int SECOND_TRY_TICKS = 2;
    /** Presses in a row without parrying that still open a window. */
    private static final int TRIES = 2;
    /** How long a press is kept while the guard is broken. */
    private static final int KEPT_TICKS = 6;
    /** With any of these there is neither guard nor parry. */
    private static final Set<ComboFlag> BUSY = EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE,
            ComboFlag.USING_ITEM, ComboFlag.HOLDING_SPELL, ComboFlag.LOCKED);

    private boolean held;
    private long pressedAt = NEVER;
    /** The press whose window may still parry, or NEVER. */
    private long windowFrom = NEVER;
    /** The last press parried something. */
    private boolean parried;
    private Parry lastParry = Parry.NONE;
    /** With the new core: presses in a row that parried nothing, the last one included. */
    private int tries;
    private long keptAt = NEVER;
    private long stanceSince = NEVER;
    private long brokenUntil = NEVER;
    private long shatteredUntil = NEVER;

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

    /**
     * The same with the new core: the second press in a row that parries nothing opens a short window, and the ones
     * after it, none, until some time passes without pressing. A parry forgives them at once. With the guard broken
     * the press is kept: {@link #opensKept}.
     */
    public boolean pressPerfect(long now, GuardTuning t, boolean server) { return pressPerfect(now, now, t, server); }

    /** @param made when it was made, if the connection says that it was not now: its window counts from then */
    public boolean pressPerfect(long now, long made, GuardTuning t, boolean server) {
        held = true;
        keptAt = broken(now) ? now : NEVER;
        if (broken(now)) return false;
        if (parried || now - pressedAt >= t.wait(false, server)) tries = 0;
        tries++;
        pressedAt = now;
        parried = false;
        windowFrom = tries <= TRIES ? made : NEVER;
        return tries <= TRIES;
    }

    /** Every tick, with the new core. True if a press kept while the guard was broken opens its window now. */
    public boolean opensKept(long now, GuardTuning t, boolean server) {
        if (keptAt == NEVER || broken(now)) return false;
        boolean down = held;
        boolean opens = now - keptAt <= KEPT_TICKS && pressPerfect(now, t, server);
        keptAt = NEVER;
        held = down;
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

    /**
     * How a blow that arrives now is parried, with the new core.
     *
     * @param steadyTicks what a steady pulse adds to the normal parry
     */
    public Parry judge(long now, int steadyTicks, GuardTuning t) {
        boolean secondTry = tries > 1;
        if (!parries(now, secondTry ? SECOND_TRY_TICKS : t.parryTicks() + steadyTicks)) return Parry.NONE;
        return !secondTry && now - windowFrom <= PERFECT_TICKS ? Parry.PERFECT : Parry.NORMAL;
    }

    /** It parried a blow. The window stays open for whatever else arrives in it. */
    public void markParried() { markParried(Parry.NONE); }

    /** The same with the new core, which tells how well. */
    public void markParried(Parry how) {
        parried = true;
        lastParry = how;
    }

    /** How the last blow was parried; {@link Parry#NONE} without the new core. */
    public Parry lastParry() { return lastParry; }

    /** No cover for this long, whatever the button does. */
    public void breakFor(long now, int ticks) {
        brokenUntil = Math.max(brokenUntil, now + ticks);
        stanceSince = NEVER;
        windowFrom = NEVER;
    }

    /** The same because a blow was too much for the guard, and not because a rival parried the player. */
    public void shatterFor(long now, int ticks) {
        breakFor(now, ticks);
        shatteredUntil = now + ticks;
    }

    /** With the new core, whether a press of this is lost now, and does not wait for the arms to come back. */
    public boolean loses(CutMatrix.Action action, long now) {
        return now < shatteredUntil && CutMatrix.of(CutMatrix.Doing.GUARD_BROKEN, action).lost();
    }

    public boolean broken(long now) { return now < brokenUntil; }

    /** Ticks left without cover. */
    public int brokenTicks(long now) { return (int) Math.max(0, brokenUntil - now); }
}
