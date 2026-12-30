package dev.doomforge.foe.core;

/**
 * One blow, as data: a warning, the moment it lands and a rest. Start from {@link #of} and change what differs.
 *
 * @param id        names its pose on the client, so it must be unique among all mobs
 * @param windup    ticks from the start of the warning until it lands
 * @param active    ticks during which it can hit; 1 for a swing, more for a leap or a charge
 * @param recovery  ticks of rest after that; 0 when another blow of the same attack follows at once
 * @param lock      ticks before it lands at which it stops turning with its target
 * @param advance   blocks it steps forward during the last ticks of the warning
 * @param power     how it is announced
 * @param guardable a guard stops it
 * @param parryable a parry turns it back
 * @param sweeping  it hits every player it reaches, not only its target
 * @param damage    health it takes, or {@link #OWN_DAMAGE} for the mob's own attack with all its effects
 * @param factor    multiplies the mob's own attack; 0 for a {@link #feint}
 */
public record Blow(String id, int windup, int active, int recovery, int lock, BlowShape shape, double advance,
        Lunge lunge, BlowPower power, boolean guardable, boolean parryable, boolean sweeping, float damage,
        float factor) {
    public static final float OWN_DAMAGE = -1;
    public static final double STEP = 0.8;
    /** The step forward is spread over this many ticks. */
    public static final int STEP_TICKS = 4;
    /** From this many ticks of warning on, the direction is fixed earlier. */
    private static final int LONG_WINDUP = 14;

    public Blow {
        if (windup < 1 || active < 1 || recovery < 0) throw new IllegalArgumentException(id);
    }

    /** A swing of a cone of 90 degrees that steps forward a little. */
    public static Blow of(String id, int windup, int recovery, double reach) {
        return new Blow(id, windup, 1, recovery, windup >= LONG_WINDUP ? 4 : 2, BlowShape.cone(reach, 90), STEP,
                Lunge.NONE, BlowPower.NORMAL, true, true, false, OWN_DAMAGE, 1);
    }

    /** An arm that starts and stops: no harm, no light and no sound. The blow it hides comes right after, with its whole warning. */
    public static Blow feint(String id, int ticks) {
        return new Blow(id, ticks, 1, 0, 0, BlowShape.none(), 0, Lunge.NONE, BlowPower.NORMAL, false, false, false, 0, 0);
    }

    /** Nothing comes of it. */
    public boolean isFeint() { return factor == 0; }

    public Blow shape(BlowShape to) {
        return new Blow(id, windup, active, recovery, lock, to, advance, lunge, power, guardable, parryable, sweeping,
                damage, factor);
    }

    public Blow advance(double blocks) {
        return new Blow(id, windup, active, recovery, lock, shape, blocks, lunge, power, guardable, parryable, sweeping,
                damage, factor);
    }

    /** Also settles who can stop it; {@link #defences} comes after this. */
    public Blow power(BlowPower to) {
        return new Blow(id, windup, active, recovery, lock, shape, advance, lunge, to, to.steel(), to.steel(), sweeping,
                damage, factor);
    }

    public Blow defences(boolean guard, boolean parry) {
        return new Blow(id, windup, active, recovery, lock, shape, advance, lunge, power, guard, parry, sweeping,
                damage, factor);
    }

    public Blow damage(float health) {
        return new Blow(id, windup, active, recovery, lock, shape, advance, lunge, power, guardable, parryable, sweeping,
                health, factor);
    }

    public Blow factor(float times) {
        return new Blow(id, windup, active, recovery, lock, shape, advance, lunge, power, guardable, parryable, sweeping,
                damage, times);
    }

    /** With so many ticks of rest after it. */
    public Blow rest(int ticks) {
        return new Blow(id, windup, active, ticks, lock, shape, advance, lunge, power, guardable, parryable, sweeping,
                damage, factor);
    }

    public Blow lock(int ticks) {
        return new Blow(id, windup, active, recovery, ticks, shape, advance, lunge, power, guardable, parryable, sweeping,
                damage, factor);
    }

    public Blow sweeps() {
        return new Blow(id, windup, active, recovery, lock, shape, advance, lunge, power, guardable, parryable, true,
                damage, factor);
    }

    /** Hurts whatever the body touches in the air, once each. Over when it lands on the ground, or after {@code mostTicks}. */
    public Blow leap(double speed, double up, int mostTicks) {
        return new Blow(id, windup, mostTicks, recovery, lock, BlowShape.contact(0.2), 0, new Lunge(speed, up), power,
                guardable, parryable, sweeping, damage, factor);
    }

    /** Runs straight ahead for {@code ticks}, hurting whatever the body touches, once each. */
    public Blow charge(double speed, int ticks) {
        return new Blow(id, windup, ticks, recovery, lock, BlowShape.contact(0.2), 0, new Lunge(speed, 0), power,
                guardable, parryable, sweeping, damage, factor);
    }

    /** Ticks from the start until the last one of the rest. */
    public int length() { return windup + active - 1 + recovery; }
}
