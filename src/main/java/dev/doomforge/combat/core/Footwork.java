package dev.doomforge.combat.core;

import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.CutMatrix.Doing;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.PlungeLanding;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.core.StanceRules;
import java.util.EnumSet;

/**
 * What the feet do, as far as the hands have to know, with the new core. One per player and per side, with the clock
 * of that side. {@link ComboState} keeps what the hands do.
 */
public final class Footwork {
    private static final long LONG_AGO = Long.MIN_VALUE / 2;

    private final StrikeWindow dash = new StrikeWindow();
    private final StrikeWindow roll = new StrikeWindow();
    private final StrikeWindow slide = new StrikeWindow();
    private long dashAt = LONG_AGO;
    private int dashTicks;
    /** The last dash dodged a blow at the last moment. */
    private boolean perfect;
    /** The last one that began: {@link #stance} says whether it still lasts. */
    private Stance stance = Stance.NONE;
    private long stanceAt = LONG_AGO;
    private int stanceTicks;
    /** Of a landing: the first tick of its strike, and the one for whoever asks later. */
    private int strikesAt;
    private int strikesLateAt;
    /** When the last strike came out of a landing before its end. */
    private long hurriedAt = LONG_AGO;
    private long squeezesUntil = LONG_AGO;
    /** Given in this stance. */
    private int strikes;
    /** The last strike was one of those. */
    private boolean counted;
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
            case ROLL, SLIDE -> {
                stands(move.stance(), now);
                combo.cutByRoll(now, early);
            }
            case PLUNGE -> stands(Stance.PLUNGE, now);
            case DOUBLE_JUMP, WALL_JUMP, LEDGE_JUMP -> jumped();
            case LEDGE, CLIMB_UP -> stands(move.stance(), now);
            case VAULT -> {
                stands(Stance.VAULT, now);
                jumping = true;
            }
            case GLIDE -> {}
        }
    }

    /** Once per tick before the hands move: moving does not lose the place in the combo. */
    public void keepPlace(long now, ComboState combo) {
        if (moving(now)) combo.remember(now);
    }

    /** @param ticks how long its push lasts */
    public void dashed(long now, int ticks) {
        endStance();
        dash.open(now, ticks);
        dashAt = now;
        dashTicks = ticks;
        perfect = false;
    }

    /** The dash in progress is a {@link dev.doomforge.mobility.core.PerfectStep}: it lets go of the hands sooner. */
    public void steppedPerfectly() { perfect = true; }

    public void rolled(long now) { stands(Stance.ROLL, now); }

    /** The feet go into this stance, out of whatever they were doing. */
    private void stands(Stance next, long now) {
        endDash();
        endStance();
        stance = next;
        stanceAt = now;
        stanceTicks = StanceRules.of(next).ticks();
        strikes = 0;
        counted = false;
        if (next == Stance.ROLL) roll.open(now, stanceTicks);
        if (next == Stance.SLIDE) slide.open(now, stanceTicks);
    }

    /**
     * A plunge touches the ground.
     *
     * @param ticks how long getting up takes
     * @param slack ticks that this side may count more than the player's own; 0 there
     */
    public void plungeLands(long now, int ticks, int slack, boolean heavy) {
        stands(Stance.PLUNGE_LANDING, now);
        stanceTicks = ticks;
        boolean charged = now - hurriedAt >= PlungeLanding.RECHARGE - slack;
        strikesAt = !charged ? ticks : heavy ? PlungeLanding.HEAVY : CutMatrix.of(Doing.PLUNGE_LANDING, Action.STRIKE).ticks();
        strikesLateAt = !charged ? ticks : heavy ? PlungeLanding.HEAVY_LATE : PlungeLanding.LATE;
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
        endStance();
        dash.close();
        jumping = true;
    }

    public void landed() { jumping = false; }

    /**
     * On the server: the player's own side is in it. Whether it lets them or not, and also if it ends sooner here, they may
     * be in a gap already and hear of it only later.
     *
     * @param slack ticks that this side may count more than the player's own
     */
    public void asked(Stance stance, long now, int slack) {
        if (StanceRules.of(stance).fitsGaps()) squeezesUntil = now + StanceRules.of(stance).ticks() + slack;
    }

    /** Whoever asked for it may still be where only the low body fits. */
    public boolean squeezes(long now) { return now < squeezesUntil; }

    /** The server did not let the player do it. */
    public void refused() {
        endStance();
        endDash();
    }

    /** This strike came out: each movement gives only one. */
    public void struck(Move move, long now) {
        if (stance(now) == Stance.PLUNGE_LANDING) {
            hurriedAt = now;
            endStance();
        }
        if (stance(now) == Stance.LEDGE) {
            // One more leaves the edge, and so does whatever goes to somebody by itself.
            counted = strikes < StanceRules.of(stance).strikes() && (move == Move.WALL || move == Move.CHAIN);
            if (counted) strikes++;
            else if (move != Move.SILENT) endStance();
        }
        if (move == Move.SLIDE) slide.close();
        if (move == Move.DASH) dash.close();
        if (move == Move.ROLL) roll.close();
    }

    /** On the player's own side: the last strike was not that one but this other. It is still only one. */
    public void corrected(Move was, Move is, long now) {
        if (counted && (was == Move.WALL || was == Move.CHAIN)) strikes--;
        counted = false;
        struck(is, now);
    }

    /** The strike in progress reached somebody. */
    public void hit() {
        if (StanceRules.of(stance).endsOnHit()) endStance();
    }

    /** A blow got through to the player. Returns whether it took them out of what they were doing. */
    public boolean hurt(long now) {
        boolean out = StanceRules.of(stance(now)).endsWhenHurt();
        if (out) endStance();
        return out;
    }

    /** Every tick with a strike in progress or the guard up. */
    public void fought(long now) { foughtAt = now; }

    public int sinceFight(long now) {
        return foughtAt == LONG_AGO ? Integer.MAX_VALUE : (int) Math.min(now - foughtAt, Integer.MAX_VALUE);
    }

    public boolean jumping() { return jumping; }

    public boolean rolling(long now) { return stance(now) == Stance.ROLL; }

    /** How the feet hold the player, of those that have a row in {@link StanceRules}. */
    public Stance stance(long now) { return now - stanceAt < stanceTicks ? stance : Stance.NONE; }

    /** Ticks since it began. */
    public int stanceAge(long now) { return (int) Math.min(now - stanceAt, Integer.MAX_VALUE); }

    /** The body is curled up, or down on the floor. */
    public boolean low(long now) { return stance != Stance.NONE && now - stanceAt < StanceRules.of(stance).lowTicks(); }

    /** The place in the combo is remembered from the end of all this. */
    public boolean moving(long now) {
        return jumping || now - dashAt <= dashTicks
                || (stance == Stance.ROLL || stance == Stance.SLIDE) && now - stanceAt <= stanceTicks;
    }

    /** Whether what the feet do still holds this back. A press meanwhile is kept, up to whoever asks. */
    public boolean holds(Action action, long now) {
        if (stance(now) != Stance.NONE) {
            long since = now - stanceAt;
            if (stance == Stance.PLUNGE_LANDING && (action == Action.STRIKE || action == Action.JUMP)) {
                return since != strikesAt && since < strikesLateAt; // What was kept is out by the next tick: the rest came late.
            }
            Cut cut = CutMatrix.of(StanceRules.of(stance).doing(), action);
            return cut.lost() || since < cut.from(0, 0, stanceTicks);
        }
        return dashing(now) && now - dashAt < CutMatrix.of(perfect ? Doing.PERFECT_DASH : Doing.GROUND_DASH, action).from(0, 0, dashTicks);
    }

    /** A press of this does nothing now, not even later. */
    public boolean loses(Action action, long now) { return CutMatrix.of(StanceRules.of(stance(now)).doing(), action).lost(); }

    /** How long the feet do not move at all after the ground, as they get up from a plunge. */
    public int rootedTicks() { return Math.min(CutMatrix.of(Doing.PLUNGE_LANDING, Action.DASH).ticks(), stanceTicks); }

    public boolean rooted(long now) { return stance(now) == Stance.PLUNGE_LANDING && now - stanceAt < rootedTicks(); }

    /** The rest of it: the steps are short. */
    public boolean slowed(long now) { return stance(now) == Stance.PLUNGE_LANDING && !rooted(now); }

    /** From the fall to the end of the landing. */
    public boolean plunges(long now) { return stance(now) == Stance.PLUNGE || stance(now) == Stance.PLUNGE_LANDING; }

    /** Every tick on both sides: something around the player may put an end to the stance. */
    public void check(MobilityFacts facts, int airTicks, long now) {
        if (StanceRules.of(stance(now)).endedBy(facts, airTicks)) endStance();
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
        facts.sinceSlide = slide.since(now);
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
        if (stance(now) == Stance.LEDGE && strikes < StanceRules.of(stance).strikes()) {
            facts.moves.add(Move.WALL);
            facts.onWall = true;
        }
        facts.moves.retainAll(table.moves());
        read(facts, now);
        return facts;
    }

    private boolean dashing(long now) { return now - dashAt < dashTicks; }

    private void endDash() {
        dash.close();
        dashAt = LONG_AGO;
    }

    /** Whatever stance it was, it is over. */
    public void endStance() {
        roll.close();
        slide.close();
        stance = Stance.NONE;
        stanceAt = LONG_AGO;
    }
}
