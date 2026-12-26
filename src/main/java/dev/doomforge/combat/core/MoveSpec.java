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
 */
public record MoveSpec(int windup, int active, int recovery, int link, float damage, float knockback, int posture,
        double reach, double arc, List<Double> push) {
    /** How long the beat lasts. It ends on the link. */
    private static final int BEAT_TICKS = 4;

    public MoveSpec {
        push = List.copyOf(push);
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
        return new MoveSpec(windup, active, recovery, link, damage + more, knockback, posture, reach, arc, push);
    }

    public HitSpec hit() { return new HitSpec(windup, duration(), damage, knockback); }
}
