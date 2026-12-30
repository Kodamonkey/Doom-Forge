package dev.doomforge.folk.core;

import java.util.List;

/**
 * What a neighbour does from one moment to the next. It decides; whoever has the body walks, looks and speaks. The first of
 * these that holds: a scene, the walk already begun, a guard raised at them, somebody who needs the room, an enemy, their
 * place, their work.
 */
public final class FolkMind {
    /** Ticks for which somebody who has been spoken to attends to nothing else. */
    public static final int TALKS = 60;
    /** Blocks at which they have something to say. */
    public static final double REMARKS_AT = 5;

    private static final double CLOSE = 1.2;
    private static final int CLOSE_TICKS = 10;
    private static final int GUARD_AGAIN = 200;
    private static final int WARY_TICKS = 40;
    private static final double STEPS_BACK = 2;
    private static final int SHOUT_AGAIN = 600;
    private static final double GREETS_AT = 6;
    private static final double GONE_AT = 12;
    private static final double AWAY = 0.8;
    /** Whoever is this far from their place leaves them room: less than from the other side of an anvil. */
    private static final double ROOM = 1.7;
    /** Before trying again a walk that may have been impossible. */
    private static final int TRY_AGAIN = 40;
    private static final int DAY = 24000;
    private static final int DUSK = 12000;
    private static final int DAWN = 23000;
    private static final int DAWN_LASTS = 2000;

    public enum State { WORKS, ALERT, STAGED }

    public enum Walk {
        NONE,
        /** Backwards, without turning. */
        BACK,
        /** Out of the way of whoever is here. */
        ASIDE,
        HOME,
        /** Where they look. */
        AHEAD
    }

    /** A photo of what is around. As it comes, nobody. */
    public static final class Senses {
        /** Of the world, in ticks, all its days together. */
        public long time;
        /** Blocks to the nearest player, and from that player to the place of this neighbour. */
        public double player = Double.POSITIVE_INFINITY;
        public double playerFromHome = Double.POSITIVE_INFINITY;
        /** Somebody four blocks away looks at them with the guard up. */
        public boolean guard;
        /** An enemy at 16 blocks with nothing in between. */
        public boolean foe;
        public double fromHome;
        /** They stand in a door, on a stair or in a passage one block wide. */
        public boolean narrow;
        /** The last walk has not ended. */
        public boolean walking;
    }

    /**
     * @param begun   changes each time that a gesture begins, also if it is the same one
     * @param walk    to begin now
     * @param far     blocks of it, for those that have a length
     * @param greets  the hand goes up, whatever the rest does
     * @param remarks they would say something, if nobody has for a while
     */
    public record Orders(State state, Gesture gesture, int begun, Walk walk, double far, boolean greets, boolean remarks,
            boolean shouts) {
    }

    /** @param away they are not in their place on purpose */
    private record Beat(Gesture gesture, int ticks, Walk walk, double far, boolean away) {
        static Beat of(Gesture gesture, int ticks) { return new Beat(gesture, ticks, Walk.NONE, 0, false); }

        static Beat going(Walk walk, double far, Gesture gesture, int ticks) { return new Beat(gesture, ticks, walk, far, true); }
    }

    private static final List<Beat> FORGE = List.of(Beat.of(Gesture.HAMMER, 240), Beat.of(Gesture.INSPECT, 60),
            Beat.of(Gesture.HAMMER, 320), Beat.going(Walk.BACK, 1, Gesture.SMOKE, 70), Beat.of(Gesture.STAND, 30));
    private static final List<Beat> ROUTE = List.of(Beat.of(Gesture.PACK, 100), Beat.of(Gesture.STAND, 80),
            Beat.of(Gesture.LOOK_FAR, 80), Beat.of(Gesture.STAND, 60), Beat.of(Gesture.EAT, 90), Beat.of(Gesture.STAND, 80),
            Beat.of(Gesture.STRAPS, 50), Beat.of(Gesture.STAND, 120));
    /** Every morning she puts her pack on, takes three steps, looks far away and comes back. */
    private static final List<Beat> LEAVES = List.of(Beat.of(Gesture.STRAPS, 50), Beat.going(Walk.AHEAD, 3, Gesture.STAND, 5),
            new Beat(Gesture.LOOK_FAR, 160, Walk.NONE, 0, true));

    private final Who who;
    private long clock;
    private Gesture now = Gesture.STAND;
    private int begun;

    private List<Beat> script;
    private int beat = -1;
    private int left;
    private long lastDawn = Long.MIN_VALUE;

    private Gesture staged;
    private int stagedLeft;
    private int talking;
    private int close;
    private int narrow;
    private long asideAgain;
    private long homeAgain;
    private long guardAgain;
    private long waryUntil;
    private long shoutAgain;
    /** Whoever is here now came from far away. */
    private boolean fresh = true;

    public FolkMind(Who who) {
        this.who = who;
        script = work();
    }

    private List<Beat> work() { return who == Who.YESCA ? FORGE : ROUTE; }

    /** A scene asks this of them, for so long, and nothing else reaches them meanwhile. */
    public void stage(Gesture gesture, int ticks) {
        staged = gesture;
        stagedLeft = ticks;
        now = gesture;
        begun++;
        interrupt();
    }

    public void unstage() { stagedLeft = 0; }

    public boolean isStaged() { return stagedLeft > 0; }

    /** Somebody has spoken to them, or they are saying something. */
    public void talks() { talking = TALKS + 1; } // This tick has begun.

    public boolean isTalking() { return talking > 0; }

    public Orders tick(Senses s) {
        clock++;
        if (stagedLeft > 0) {
            stagedLeft--;
            return orders(State.STAGED, staged, Walk.NONE, 0);
        }
        talking = Math.max(0, talking - 1);
        if (s.player > GONE_AT) {
            fresh = true;
        }
        if (s.walking) {
            close = 0;
            narrow = 0;
            boolean asWell = clock < waryUntil || beat >= 0 && script.get(beat).away;
            return orders(State.WORKS, asWell ? now : Gesture.STAND, Walk.NONE, 0);
        }
        if (who == Who.ZARZA && s.guard && clock >= guardAgain) {
            guardAgain = clock + GUARD_AGAIN;
            waryUntil = clock + WARY_TICKS;
            interrupt();
            return orders(State.WORKS, Gesture.WARY, Walk.BACK, STEPS_BACK);
        }
        if (clock < waryUntil) {
            return orders(State.WORKS, Gesture.WARY, Walk.NONE, 0);
        }
        if (inTheWay(s)) {
            asideAgain = clock + TRY_AGAIN;
            interrupt();
            return orders(State.WORKS, Gesture.STAND, Walk.ASIDE, 0);
        }
        if (s.foe) {
            interrupt();
            boolean shouts = clock >= shoutAgain;
            if (shouts) {
                shoutAgain = clock + SHOUT_AGAIN;
            }
            Orders points = orders(State.ALERT, Gesture.POINT, Walk.NONE, 0);
            return new Orders(points.state, points.gesture, points.begun, points.walk, 0, false, false, shouts);
        }
        return atHome(s);
    }

    private boolean inTheWay(Senses s) {
        close = s.player <= CLOSE && talking == 0 ? close + 1 : 0;
        narrow = s.narrow ? narrow + 1 : 0;
        if (clock < asideAgain || close < CLOSE_TICKS && narrow < CLOSE_TICKS) {
            return false;
        }
        close = 0;
        narrow = 0;
        return true;
    }

    private Orders atHome(Senses s) {
        boolean greets = fresh && s.player <= GREETS_AT;
        fresh &= !greets;
        boolean remarks = s.player <= REMARKS_AT && talking == 0;
        Orders does = works(s);
        return new Orders(does.state, does.gesture, does.begun, does.walk, does.far, greets, remarks, false);
    }

    private Orders works(Senses s) {
        if (talking > 0) {
            return orders(State.WORKS, Gesture.STAND, Walk.NONE, 0);
        }
        long day = Math.floorDiv(s.time + DAY - DAWN, DAY);
        if (who == Who.ZARZA && Math.floorMod(s.time + DAY - DAWN, DAY) < DAWN_LASTS && day != lastDawn) {
            lastDawn = day;
            begin(LEAVES);
        }
        boolean away = script == LEAVES || beat >= 0 && left > 0 && script.get(beat).away;
        if (!away && s.fromHome > AWAY) {
            if (s.playerFromHome > ROOM && clock >= homeAgain) {
                homeAgain = clock + TRY_AGAIN;
                interrupt();
                return orders(State.WORKS, Gesture.STAND, Walk.HOME, 0);
            }
            return orders(State.WORKS, Gesture.STAND, Walk.NONE, 0);
        }
        int hour = (int) Math.floorMod(s.time, DAY);
        if (script != LEAVES && hour >= DUSK && hour < DAWN) {
            interrupt();
            return orders(State.WORKS, Gesture.SIT, Walk.NONE, 0);
        }
        Walk walk = Walk.NONE;
        if (left <= 0) {
            if (++beat >= script.size()) {
                boolean left = script == LEAVES;
                begin(work());
                if (left) {
                    return works(s); // They are not in their place yet.
                }
                beat = 0;
            }
            Beat next = script.get(beat);
            left = next.ticks;
            walk = next.walk;
            now = null; // The same one twice in a row begins twice.
        }
        left--;
        Beat is = script.get(beat);
        return orders(State.WORKS, is.gesture, walk, is.far);
    }

    private void begin(List<Beat> what) {
        script = what;
        beat = -1;
        left = 0;
    }

    /** Whatever they were at begins again from the start. */
    private void interrupt() { begin(work()); }

    private Orders orders(State state, Gesture gesture, Walk walk, double far) {
        if (gesture != now) {
            now = gesture;
            begun++;
        }
        return new Orders(state, gesture, begun, walk, far, false, false, false);
    }
}
