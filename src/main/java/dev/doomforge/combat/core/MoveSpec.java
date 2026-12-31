package dev.doomforge.combat.core;

import java.util.List;

/**
 * The numbers of one strike. Times in ticks, distances in blocks.
 *
 * @param windup   before the contact
 * @param active   how many ticks the blade cuts; each target is hit once
 * @param recovery after them
 * @param link     tick on which the next strike comes if it is asked for on the beat; the whole length if it has none
 * @param damage   as a share of the weapon's
 * @param posture  what it takes from a rival on guard; {@link StrikePosture} says the rest
 * @param reach    how far it gets
 * @param arc      full width of what it covers, in degrees
 * @param push     blocks forward on each tick from its start; empty if it does not move the player
 * @param cuts     how many times it reaches each target between those ticks. Damage and posture are of all of them
 * @param slow     ticks that it leaves whoever it reaches walking slower
 */
public record MoveSpec(int windup, int active, int recovery, int link, float damage, float knockback, int posture,
        double reach, double arc, List<Double> push, int cuts, int slow) {
    /** How long the beat lasts. It ends on the link. */
    private static final int BEAT_TICKS = 4;

    public MoveSpec {
        push = List.copyOf(push);
    }

    /** One that reaches each target once and slows nobody. */
    public MoveSpec(int windup, int active, int recovery, int link, float damage, float knockback, int posture,
            double reach, double arc, List<Double> push) {
        this(windup, active, recovery, link, damage, knockback, posture, reach, arc, push, 1, 0);
    }

    /** A hit as it is without the new core: it cuts for one tick and has no beat. */
    static MoveSpec of(HitSpec h) { return of(h, 0, 0, 0); }

    static MoveSpec of(HitSpec h, int posture, double reach, double arc) {
        return new MoveSpec(h.impactTick(), 1, h.durationTicks() - h.impactTick() - 1, h.durationTicks(),
                h.damageFraction(), h.knockback(), posture, reach, arc, List.of());
    }

    public int duration() { return windup + active + recovery; }

    public boolean hasBeat() { return link < duration(); }

    /** First tick of the beat: when the edge shines. Never before the one after the contact. */
    public int beatFrom() { return Math.max(windup + 1, link - BEAT_TICKS + 1); }

    /** Whether a press this many ticks after it began is on the beat, give or take {@code slack}. */
    public boolean onBeat(long tick, int slack) {
        return hasBeat() && tick >= beatFrom() - slack && tick <= link + slack;
    }

    MoveSpec harder(float more) {
        return new MoveSpec(windup, active, recovery, link, damage + more, knockback, posture, reach, arc, push, cuts, slow);
    }

    /** The same for whoever takes longer to get there. */
    MoveSpec landingAt(int tick) {
        return tick <= windup ? this : new MoveSpec(tick, active, recovery, link + tick - windup, damage, knockback, posture, reach, arc,
                push, cuts, slow);
    }

    /** Whether a new cut begins this many ticks after the first contact: the last one, on the last tick. */
    boolean cutsAgain(long tick) {
        return cuts > 1 && tick > 0 && tick % Math.max(1, (active - 1) / (cuts - 1)) == 0;
    }

    /** As one of its cuts. */
    public HitSpec hit() { return new HitSpec(windup, duration(), damage / cuts, knockback); }
}
