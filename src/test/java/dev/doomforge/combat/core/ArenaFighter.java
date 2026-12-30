package dev.doomforge.combat.core;

import dev.doomforge.combat.core.CutMatrix.Action;
import dev.doomforge.combat.core.CutMatrix.Doing;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.core.StanceRules;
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
    enum Key { DASH, ROLL, SLIDE, CLICK, HOLD, GUARD, JUMP }

    private static final int PUSH = 6, DASH_WAIT = 15, OPEN_TICKS = 30, LONG_AGO = -1000;
    private static final ComboTuning T = ComboTuning.defaults();
    private static final CriticalTuning CRITICAL = CriticalTuning.defaults();
    private final MoveTable table;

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
    private final StrikeWindow dash = new StrikeWindow(), roll = new StrikeWindow(),
            slide = new StrikeWindow();
    private long dashAt = LONG_AGO, rollAt = LONG_AGO, slideAt = LONG_AGO, parriedAt = LONG_AGO, openUntil = LONG_AGO;
    private Key feet;
    private boolean held, afterParry, flying, opens = true;
    private int seq;

    ArenaFighter() { this(MoveTable.SWORD); }

    ArenaFighter(MoveTable table) { this.table = table; }

    /** Its parries leave nobody open. */
    ArenaFighter opensNobody() { opens = false; return this; }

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
        if (key == Key.SLIDE) {
            combo.cutByFeet(t);
            slide.open(t, StanceRules.of(Stance.SLIDE).ticks());
            slideAt = t;
        }
        if (key == Key.JUMP) combo.launch(table);
        if (combo.landed() && combo.move() == Move.LAUNCH && t == combo.hitStart() + combo.spec().windup() + Lift.FOLLOWS) {
            flying = true;
            combo.jumped(t);
        }
        if (key == Key.GUARD) { combo.cutByGuard(t); guard.pressPerfect(t, GuardTuning.defaults(), false); }
        if (blows.contains(t) && guard.judge(t, 0, GuardTuning.defaults()) != Parry.NONE) parry(t);
        if (t - dashAt <= PUSH || t - rollAt <= PUSH || slide.since(t) == 0 || flying) combo.remember(t);
        if (key == Key.CLICK || key == Key.HOLD) {
            held = key == Key.HOLD;
            combo.press(t, ++seq, StrikeOrder.of(choose(t)), flags(t), table, T, false);
        } else if (combo.buffered()) {
            combo.choose(choose(t));
        }
        if (held && !flying && combo.active() && streak.charged(CRITICAL)) combo.awaitCritical(table.spec(Move.CRITICAL, 0), seq + 1, false);
        for (ComboEvent e : combo.tick(t, flags(t), T, false)) happened(e, t);
    }

    private void moveFeet(int t) {
        if (feet == null) return;
        boolean rolls = feet == Key.ROLL;
        Doing doing = t - rollAt < PUSH ? Doing.ROLL : t - dashAt < PUSH ? Doing.GROUND_DASH
                : !combo.active() ? Doing.FREE : combo.landed() ? Doing.HIT_LANDED : Doing.HIT_WINDUP;
        long since = t - (doing == Doing.ROLL ? rollAt : doing == Doing.GROUND_DASH ? dashAt : combo.hitStart());
        MoveSpec spec = combo.active() ? table.spec(combo.move(), Math.max(0, combo.hitIndex())) : MoveSpec.of(new HitSpec(0, PUSH, 0, 0));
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
        openUntil = opens ? t + OPEN_TICKS : openUntil;
        parriedAt = t;
    }

    private Move choose(int t) {
        StrikeChoice.Facts f = new StrikeChoice.Facts();
        f.moves = EnumSet.copyOf(StrikeChoice.ARENA);
        f.moves.retainAll(table.moves());
        f.held = held && flying;
        f.sinceParry = parriedAt == LONG_AGO || t <= openUntil ? StrikeWindow.NEVER : (int) (t - parriedAt);
        f.sinceSlide = slide.since(t);
        combo.air().read(f, flying, table);
        f.open = t <= openUntil;
        f.sinceDash = dash.since(t);
        f.sinceRoll = roll.since(t);
        return StrikeChoice.choose(f).move();
    }

    /** The feet hold the hands back until the tick that the matrix says. */
    private Set<ComboFlag> flags(int t) {
        boolean waits = t - dashAt < CutMatrix.of(Doing.GROUND_DASH, Action.STRIKE).ticks()
                || t - rollAt < CutMatrix.of(Doing.ROLL, Action.STRIKE).ticks()
                || slide.since(t) == 0 && t - slideAt < CutMatrix.of(Doing.SLIDE, Action.STRIKE).ticks();
        return waits ? EnumSet.of(ComboFlag.DASHING) : EnumSet.noneOf(ComboFlag.class);
    }

    private void happened(ComboEvent e, int t) {
        switch (e.type()) {
            case STARTED -> {
                end = t + combo.hit().durationTicks();
                if (e.move() == Move.DASH) dash.close();
                if (e.move() == Move.ROLL) roll.close();
                if (e.move() == Move.SLIDE) slide.close();
                if (e.move() == Move.ANSWER) parriedAt = LONG_AGO;
                if (e.critical()) {
                    afterParry = t <= openUntil;
                    openUntil = LONG_AGO;
                    streak.lose();
                    held = false;
                }
            }
            case IMPACT -> {
                contacts.add(e.move() + " " + t);
                for (int i = 1; i < combo.spec().cuts(); i++) damage += combo.hit().damageFraction();
                damage += combo.hit().damageFraction();
                float took = StrikePosture.of(e.move(), table.spec(e.move(), Math.max(0, e.hit())), false, combo.timed(),
                        combo.repeated());
                posture += e.critical() && afterParry ? StrikePosture.afterParry(took) : took;
                if (!e.critical()) streak.connect(t, CRITICAL);
            }
            default -> { }
        }
    }
}
