package dev.doomforge.rival.core;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.foe.core.Attack;
import java.util.ArrayList;
import java.util.List;

/**
 * What decides for a rival. It is told what it sees once a tick and answers with a {@link Plan}; its body does the
 * rest. Kinds of rival extend it, and a particular one can be taught more with {@link #learn}.
 */
public abstract class Mind {
    private static final long NEVER = Long.MIN_VALUE / 2;

    private static final class Known {
        final Trick trick;
        long readyAt;

        Known(Trick trick, long readyAt) {
            this.trick = trick;
            this.readyAt = readyAt;
        }
    }

    protected final Chance chance;
    private final List<Known> tricks = new ArrayList<>();
    private Stance stance = Stance.FREE;
    private long stanceSince = NEVER;
    private long stanceUntil = NEVER;
    private int lastSwing;
    /** When the opponent last started a blow close enough to be answered. */
    private long swungAt = NEVER;
    private boolean fresh;
    private boolean helpless;

    protected Mind(Chance chance) {
        this.chance = chance;
    }

    public final Stance stance() { return stance; }

    /** Ticks it has been in this stance, from 0. */
    public final int stanceAge(long now) { return (int) Math.min(now - stanceSince, 10_000); }

    /** Teaches it one more attack. The first one comes after a while. */
    public final void learn(Trick trick, long now) {
        tricks.add(new Known(trick, now + chance.between(trick.everyMin() / 2, trick.everyMax() / 2)));
    }

    /** Forgets it: another phase begins. */
    public final void forget(String name) { tricks.removeIf(k -> k.trick.name().equals(name)); }

    /** Once a tick while nothing holds it. */
    public final Plan think(long now, Senses s) {
        helpless = false;
        settle(now);
        fresh = s.swing() != 0 && s.swing() != lastSwing;
        if (fresh) swungAt = now;
        lastSwing = s.swing() == 0 ? lastSwing : s.swing();
        return decide(now, s);
    }

    /** Once a tick while it strikes or is staggered: its hands are taken. */
    public final void endure(long now, Senses s, boolean staggered) {
        helpless = staggered;
        lastSwing = s.swing() == 0 ? lastSwing : s.swing();
        fresh = false;
        if (stance != Stance.BROKEN) take(Stance.FREE, now, 0);
        settle(now);
        held(now, s);
    }

    /** Once a tick while it hides from somebody it cannot reach: it only covers itself. */
    public void shelter(long now, Senses s) {
        helpless = false;
        fresh = false;
        settle(now);
    }

    /** Time passes, whether or not anybody is there. */
    protected void settle(long now) {
        if (stance != Stance.FREE && now >= stanceUntil) take(Stance.FREE, now, 0);
    }

    protected abstract Plan decide(long now, Senses s);

    protected void held(long now, Senses s) {
    }

    /** The attack it had asked for has begun. */
    public void began(Attack attack, long now) {
        for (Known known : tricks) {
            if (known.trick.attack() == attack) {
                known.readyAt = now + chance.between(known.trick.everyMin(), known.trick.everyMax());
            }
        }
    }

    /** The attack is over, or was cut. */
    public abstract void ended(boolean cut, long now);

    /** Something of a player's reaches it. */
    public abstract Answer answer(Hit hit, long now);

    /** A player has parried one of its blows. Returns the ticks it is helpless, or 0 to leave the common ones. */
    public int parried(long now) { return 0; }

    /** The same with the new core, which tells how well. */
    public int parried(long now, Parry how) { return parried(now); }

    /**
     * With the new core, a player has dashed out of one of its unstoppable blows at the last moment, and that takes
     * so much of its posture. Returns the ticks it is helpless for having lost all of it, or 0.
     */
    public int stepped(long now, float posture) { return 0; }

    /** From 0 to 1: how much posture is left. Always full for whoever has none. */
    public float posture() { return 1; }

    /** Whole again, and with nobody in front. */
    public void rest(long now) {
        take(Stance.FREE, now, 0);
        lastSwing = 0;
        swungAt = NEVER;
    }

    /** The opponent has just started a blow: the moment to answer it. */
    protected final boolean fresh() { return fresh; }

    /** Staggered: no wonder it is hit. */
    protected final boolean helpless() { return helpless; }

    /** The opponent has started some blow in the last ticks. */
    protected final boolean pressed(long now, int ticks) { return now - swungAt <= ticks; }

    protected final void take(Stance next, long now, int ticks) {
        if (stance != next) {
            stance = next;
            stanceSince = now;
        }
        stanceUntil = now + ticks;
    }

    /** One of its own attacks that is due and fits where the opponent is and what it does, or null. */
    protected final Attack trick(long now, Senses s) {
        for (Known known : tricks) {
            if (now >= known.readyAt && s.distance() >= known.trick.nearest() && s.distance() <= known.trick.furthest()
                    && known.trick.against().fits(s.foe())) {
                return known.trick.attack();
            }
        }
        return null;
    }
}
