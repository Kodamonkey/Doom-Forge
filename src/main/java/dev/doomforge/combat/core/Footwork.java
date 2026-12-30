package dev.doomforge.combat.core;

import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.CutMatrix.Doing;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.Roll;
import java.util.EnumSet;

/**
 * What the feet do, as far as the hands have to know, with the new core. One per player and per side, with the clock
 * of that side. {@link ComboState} keeps what the hands do.
 */
public final class Footwork {
    private static final long LONG_AGO = Long.MIN_VALUE / 2;

    private final StrikeWindow dash = new StrikeWindow();
    private final StrikeWindow roll = new StrikeWindow();
    private long dashAt = LONG_AGO;
    private int dashTicks;
    /** The last dash dodged a blow at the last moment. */
    private boolean perfect;
    private long rollAt = LONG_AGO;
    /** In the air because of a jump, and not of a fall. */
    private boolean jumping;
    private long foughtAt = LONG_AGO;

    /**
     * The player begins a movement. Before the hands do anything in this tick.
     *
     * @param early ticks that it may be heard of before its time; 0 on the player's own side
     */
    public void moves(MobilityMove move, long now, int dashTicks, int early, ComboState combo) {
        switch (move) {
            case DASH -> {
                dashed(now, dashTicks);
                combo.cutByFeet(now);
            }
            case ROLL -> {
                rolled(now);
                combo.cutByRoll(now, early);
            }
            case DOUBLE_JUMP, WALL_JUMP -> jumped();
            case GLIDE, PLUNGE -> {}
        }
    }

    /** Once per tick before the hands move: moving does not lose the place in the combo. */
    public void keepPlace(long now, ComboState combo) {
        if (moving(now)) combo.remember(now);
    }

    /** @param ticks how long its push lasts */
    public void dashed(long now, int ticks) {
        endRoll();
        dash.open(now, ticks);
        dashAt = now;
        dashTicks = ticks;
        perfect = false;
    }

    /** The dash in progress is a {@link dev.doomforge.mobility.core.PerfectStep}: it lets go of the hands sooner. */
    public void steppedPerfectly() { perfect = true; }

    public void rolled(long now) {
        endDash();
        roll.open(now, Roll.TICKS);
        rollAt = now;
    }

    /**
     * A fall ends in a roll: it begins on the next tick, and the strike in progress stops as for any other.
     *
     * @param early ticks that it may be heard of before its time; 0 on the player's own side
     */
    public void tumbles(long now, int early, ComboState combo) {
        rolled(now + 1);
        combo.cutByRoll(now, early);
    }

    /** A jump of any kind. The push of a dash goes on, but its strike is gone. */
    public void jumped() {
        endRoll();
        dash.close();
        jumping = true;
    }

    public void landed() { jumping = false; }

    /** The server did not let the player dash or roll. */
    public void refused() {
        endRoll();
        endDash();
    }

    /** This strike came out: each movement gives only one. */
    public void struck(Move move) {
        if (move == Move.DASH) dash.close();
        if (move == Move.ROLL) roll.close();
    }

    /** Every tick with a strike in progress or the guard up. */
    public void fought(long now) { foughtAt = now; }

    public int sinceFight(long now) {
        return foughtAt == LONG_AGO ? Integer.MAX_VALUE : (int) Math.min(now - foughtAt, Integer.MAX_VALUE);
    }

    public boolean jumping() { return jumping; }

    public boolean rolling(long now) { return now - rollAt < Roll.TICKS; }

    /** The body is curled up. */
    public boolean low(long now) { return now - rollAt < Roll.LOW_TICKS; }

    /** The place in the combo is remembered from the end of all this. */
    public boolean moving(long now) { return jumping || now - dashAt <= dashTicks || now - rollAt <= Roll.TICKS; }

    /** Whether a dash or a roll still holds this back. A press meanwhile is kept, up to whoever asks. */
    public boolean holds(Action action, long now) {
        if (rolling(now)) return now - rollAt < CutMatrix.of(Doing.ROLL, action).ticks();
        return dashing(now) && now - dashAt < CutMatrix.of(perfect ? Doing.PERFECT_DASH : Doing.GROUND_DASH, action).from(0, 0, dashTicks);
    }

    /** The same for the guard proper: in a dash its parry goes ahead of it. */
    public boolean holdsStance(long now) {
        return holds(Action.GUARD, now) || dashing(now) && now - dashAt < CutMatrix.STANCE_IN_DASH;
    }

    /** Whether this may come out now, out of what the feet do and out of the strike in progress. */
    public boolean lets(Action action, long now, ComboState combo) {
        if (holds(action, now)) return false;
        if (!combo.active()) return true;
        Doing strike = combo.move() == Move.CRITICAL ? combo.landed() ? Doing.CRITICAL_LANDED : Doing.CRITICAL_WINDUP
                : combo.landed() ? Doing.HIT_LANDED : Doing.HIT_WINDUP;
        return now - combo.hitStart() >= CutMatrix.of(strike, action).from(combo.spec(), false);
    }

    /** For {@link StrikeChoice}. */
    public void read(StrikeChoice.Facts facts, long now) {
        facts.sinceDash = dash.since(now);
        facts.sinceRoll = roll.since(now);
    }

    /**
     * What the player's strikes hang on now.
     *
     * @param open there is somebody defenceless in front of them
     * @param pays there is stamina for a critical
     */
    public StrikeChoice.Facts facts(MoveTable table, boolean open, boolean pays, long now) {
        StrikeChoice.Facts facts = new StrikeChoice.Facts();
        facts.open = open;
        facts.paysCritical = pays;
        facts.moves = EnumSet.copyOf(StrikeChoice.ARENA);
        facts.moves.retainAll(table.moves());
        read(facts, now);
        return facts;
    }

    private boolean dashing(long now) { return now - dashAt < dashTicks; }

    private void endDash() {
        dash.close();
        dashAt = LONG_AGO;
    }

    private void endRoll() {
        roll.close();
        rollAt = LONG_AGO;
    }
}
