package dev.doomforge.combat.core;

import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.CutMatrix.Doing;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * A player with a sword and a rival that never answers, played tick by tick with the rules of the Arena. Keys go in
 * by tick; contacts, damage and posture come out. The feet only keep time: where anybody stands is not its business.
 */
final class ArenaFighter {
    enum Key { DASH, ROLL, CLICK, HOLD, GUARD }

    private static final int PUSH = 6, DASH_WAIT = 15, OPEN_TICKS = 30, LONG_AGO = -1000;
    private static final ComboTuning T = ComboTuning.defaults();
    private static final CriticalTuning CRITICAL = CriticalTuning.defaults();
    private static final MoveTable SWORD = MoveTable.SWORD;

    final ComboState combo = new ComboState();
    final GuardState guard = new GuardState();
    /** "DASH 7": what made contact and when. */
    final List<String> contacts = new ArrayList<>();
    double damage;
    double posture;
    /** When the last strike is over. */
    long end;

    private final Map<Integer, Key> keys = new TreeMap<>();
    private final Set<Integer> blows = new java.util.HashSet<>();
    private final StreakState streak = new StreakState();
    private final StrikeWindow dash = new StrikeWindow(), roll = new StrikeWindow();
    private long dashAt = LONG_AGO, rollAt = LONG_AGO, openUntil = LONG_AGO;
    private Key feet;
    private boolean held, afterParry;
    private int seq;

    ArenaFighter press(int tick, Key key) { keys.put(tick, key); return this; }

    /** A blow of the rival's that lands on that tick, and that the guard has to parry. */
    ArenaFighter blow(int tick) { blows.add(tick); return this; }

    ArenaFighter play(int last) {
        for (int t = 0; t <= last; t++) tick(t);
        return this;
    }

    private void tick(int t) {
        Key key = keys.get(t);
        if (key == Key.DASH || key == Key.ROLL) feet = key;
        moveFeet(t);
        if (key == Key.GUARD) { combo.cutByGuard(t); guard.pressPerfect(t, GuardTuning.defaults(), false); }
        if (blows.contains(t) && guard.judge(t, 0, GuardTuning.defaults()) != Parry.NONE) parry(t);
        if (t - dashAt <= PUSH || t - rollAt <= PUSH) combo.remember(t);
        if (key == Key.CLICK || key == Key.HOLD) {
            held = key == Key.HOLD;
            combo.press(t, ++seq, StrikeOrder.of(choose(t)), flags(t), SWORD, T, false);
        } else if (combo.buffered()) {
            combo.choose(choose(t));
        }
        if (held && combo.active() && streak.charged(CRITICAL)) combo.awaitCritical(SWORD.spec(Move.CRITICAL, 0), seq + 1, false);
        for (ComboEvent e : combo.tick(t, flags(t), T, false)) happened(e, t);
    }

    private void moveFeet(int t) {
        if (feet == null) return;
        boolean rolls = feet == Key.ROLL;
        Doing doing = t - rollAt < PUSH ? Doing.ROLL : t - dashAt < PUSH ? Doing.GROUND_DASH
                : !combo.active() ? Doing.FREE : combo.landed() ? Doing.HIT_LANDED : Doing.HIT_WINDUP;
        long since = t - (doing == Doing.ROLL ? rollAt : doing == Doing.GROUND_DASH ? dashAt : combo.hitStart());
        MoveSpec spec = combo.active() ? SWORD.spec(combo.move(), Math.max(0, combo.hitIndex())) : MoveSpec.of(new HitSpec(0, PUSH, 0, 0));
        if (since < CutMatrix.of(doing, rolls ? Action.ROLL : Action.DASH).from(spec, false)) return;
        if (!rolls && t - dashAt < DASH_WAIT) return;
        combo.cutByFeet(t);
        (rolls ? roll : dash).open(t, PUSH);
        if (rolls) rollAt = t; else dashAt = t;
        feet = null;
    }

    private void parry(int t) {
        guard.markParried();
        combo.parried(t);
        streak.charge(t, CRITICAL);
        openUntil = t + OPEN_TICKS;
    }

    private Move choose(int t) {
        StrikeChoice.Facts f = new StrikeChoice.Facts();
        f.moves = StrikeChoice.ARENA;
        f.open = t <= openUntil;
        f.sinceDash = dash.since(t);
        f.sinceRoll = roll.since(t);
        return StrikeChoice.choose(f).move();
    }

    /** The feet hold the hands back until the tick that the matrix says. */
    private Set<ComboFlag> flags(int t) {
        boolean waits = t - dashAt < CutMatrix.of(Doing.GROUND_DASH, Action.STRIKE).ticks()
                || t - rollAt < CutMatrix.of(Doing.ROLL, Action.STRIKE).ticks();
        return waits ? EnumSet.of(ComboFlag.DASHING) : EnumSet.noneOf(ComboFlag.class);
    }

    private void happened(ComboEvent e, int t) {
        switch (e.type()) {
            case STARTED -> {
                end = t + combo.hit().durationTicks();
                if (e.move() == Move.DASH) dash.close();
                if (e.move() == Move.ROLL) roll.close();
                if (e.critical()) {
                    afterParry = t <= openUntil;
                    openUntil = LONG_AGO;
                    streak.lose();
                    held = false;
                }
            }
            case IMPACT -> {
                contacts.add(e.move() + " " + t);
                damage += combo.hit().damageFraction();
                float took = StrikePosture.of(e.move(), SWORD.spec(e.move(), Math.max(0, e.hit())), false, combo.timed(),
                        combo.repeated());
                posture += e.critical() && afterParry ? StrikePosture.afterParry(took) : took;
                if (!e.critical()) streak.connect(t, CRITICAL);
            }
            default -> { }
        }
    }
}
