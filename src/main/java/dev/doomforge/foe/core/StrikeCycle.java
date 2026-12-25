package dev.doomforge.foe.core;

/** Carries an attack from its first warning to its last rest. One call to {@link #tick} per game tick after {@link #begin}. */
public final class StrikeCycle {
    /** What has just happened. */
    public enum Event {
        NONE,
        /** From now on it no longer turns. */
        LOCKED,
        /** The first tick on which it can hit. */
        LANDS,
        /** Still able to hit. */
        HITTING,
        /** The rest begins. */
        RESTS,
        /** The next blow of the attack has begun. */
        NEXT,
        /** The attack is over. */
        OVER
    }

    private Attack attack;
    private int index;
    private int tick;
    /** Ticks the current blow was able to hit; less than planned if it landed early. */
    private int active;

    public void begin(Attack next) {
        attack = next;
        index = 0;
        tick = 0;
        active = blow().active();
    }

    public void cut() { attack = null; }

    public boolean busy() { return attack != null; }

    /** The current blow; null when idle. */
    public Blow blow() { return attack == null ? null : attack.blows().get(index); }

    public int index() { return index; }

    /** Ticks since the warning of the current blow began. */
    public int elapsed() { return tick; }

    public int activeTicks() { return active; }

    public StrikePhase phase() {
        if (attack == null) return StrikePhase.NONE;
        if (tick < blow().windup()) return StrikePhase.WINDUP;
        return tick < blow().windup() + active ? StrikePhase.ACTIVE : StrikePhase.RECOVERY;
    }

    /** The direction is fixed. */
    public boolean locked() { return attack != null && tick >= blow().windup() - blow().lock(); }

    /** One of the last ticks of the warning, on which it steps forward. */
    public boolean stepping() {
        return attack != null && tick > blow().windup() - Blow.STEP_TICKS && tick <= blow().windup();
    }

    /** Ticks left until the attack can no longer hit; negative after that. */
    public int untilLastImpact() {
        int left = -tick + blow().windup() + active - 1;
        for (int i = index + 1; i < attack.blows().size(); i++) {
            left += attack.blows().get(i - 1).recovery() + attack.blows().get(i).windup() + attack.blows().get(i).active() - 1;
        }
        return left;
    }

    /** A leap has touched the ground: the rest begins on the next tick. */
    public void endActive() {
        if (phase() == StrikePhase.ACTIVE) active = tick - blow().windup() + 1;
    }

    public Event tick() {
        if (attack == null) return Event.NONE;
        Blow blow = blow();
        int end = blow.windup() + active - 1 + blow.recovery();
        tick++;
        if (tick > end) {
            if (index + 1 == attack.blows().size()) {
                attack = null;
                return Event.OVER;
            }
            index++;
            tick = 1; // It began on the tick on which the one before ended.
            active = blow().active();
            return Event.NEXT;
        }
        if (tick == blow.windup() - blow.lock()) return Event.LOCKED;
        if (tick == blow.windup()) return Event.LANDS;
        if (tick > blow.windup() && tick < blow.windup() + active) return Event.HITTING;
        return tick == blow.windup() + active ? Event.RESTS : Event.NONE;
    }
}
