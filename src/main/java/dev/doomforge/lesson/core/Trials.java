package dev.doomforge.lesson.core;

import dev.doomforge.combat.core.Move;
import dev.doomforge.lesson.core.Sign.Answer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;

/** The ways of asking for something. Each {@link Goal} is one of them with its numbers. */
final class Trials {
    static final Set<Answer> PARRIES = Set.of(Answer.PARRIED, Answer.JUST_PARRIED);

    private static final int SERIES = 3;
    /** Ticks without the next one after which a series is not going on. A little more than the combo is remembered. */
    private static final int SERIES_LAPSES = 40;
    /** From an answer to the strike that goes with it. Whoever has been parried stays open for less. */
    private static final int THEN = 30;
    /** A strike this soon after a dash began was meant to be its strike. */
    private static final int MEANT = 20;
    /** A roll this soon after a contact saved its recovery. */
    private static final int STRAIGHT_AFTER = 12;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private Trials() {
    }

    private static List<Mark> lights(int of, int lit) {
        List<Mark> marks = new ArrayList<>(Collections.nCopies(of, Mark.EMPTY));
        Collections.fill(marks.subList(0, Math.clamp(lit, 0, of)), Mark.DONE);
        return marks;
    }

    /** Whole combos of three. */
    static final class Series implements Trial {
        private final boolean onBeat;
        private final int wanted;
        private int whole;
        private int place;
        /** The rest of this one counts for nothing. */
        private boolean spoilt;
        private long last = NEVER;

        Series(boolean onBeat, int wanted) {
            this.onBeat = onBeat;
            this.wanted = wanted;
        }

        @Override
        public Outcome see(Sign sign, long now) {
            if (sign instanceof Sign.Strike strike && strike.move() == Move.CHAIN) return strike(strike, now);
            if (place == 0 || now - last <= SERIES_LAPSES) return Outcome.NOTHING;
            place = 0;
            return Outcome.failed(Cause.LATE);
        }

        private Outcome strike(Sign.Strike strike, long now) {
            last = now;
            boolean halfway = place > 0;
            if (strike.place() == 0) {
                spoilt = false;
                place = 0;
            } else if (spoilt || strike.place() != place) {
                return Outcome.NOTHING;
            }
            if (!strike.landed()) return spoil(Cause.FAR);
            if (onBeat && strike.place() > 0 && !strike.onBeat()) return spoil(strike.off());
            place++;
            if (strike.place() == 0) return halfway ? Outcome.failed(Cause.LATE) : onBeat ? Outcome.NOTHING : Outcome.CLOSER;
            if (place < SERIES) return Outcome.CLOSER;
            place = 0;
            spoilt = true;
            return ++whole >= wanted ? Outcome.MET : Outcome.CLOSER;
        }

        private Outcome spoil(@Nullable Cause cause) {
            spoilt = true;
            place = 0;
            return Outcome.failed(cause);
        }

        @Override
        public List<Mark> marks() {
            return wanted > 1 ? lights(wanted, whole) : onBeat ? lights(SERIES - 1, whole > 0 ? SERIES : place - 1)
                    : lights(SERIES, whole > 0 ? SERIES : place);
        }

        @Override
        public void again() {
            place = 0;
            spoilt = true;
        }
    }

    static final class Leap implements Trial {
        private boolean over;

        @Override
        public Outcome see(Sign sign, long now) {
            if (!(sign instanceof Sign.Leap leap)) return Outcome.NOTHING;
            over = leap.over();
            return over ? Outcome.MET : Outcome.failed(leap.why());
        }

        @Override
        public List<Mark> marks() { return lights(1, over ? 1 : 0); }

        @Override
        public void again() {
        }
    }

    /** One strike of this kind that lands. */
    static final class Lunge implements Trial {
        private final Move move;
        private long dashed = NEVER;
        private boolean done;

        Lunge(Move move) {
            this.move = move;
        }

        @Override
        public Outcome see(Sign sign, long now) {
            if (sign instanceof Sign.Step step && !step.roll()) {
                dashed = now;
            } else if (sign instanceof Sign.Strike strike) {
                if (strike.move() == move) {
                    done = strike.landed();
                    return done ? Outcome.MET : Outcome.failed(Cause.FAR);
                }
                if (move == Move.DASH && strike.move() == Move.CHAIN && now - dashed < MEANT) {
                    dashed = NEVER;
                    return Outcome.failed(Cause.LATE);
                }
            }
            return Outcome.NOTHING;
        }

        @Override
        public List<Mark> marks() { return lights(1, done ? 1 : 0); }

        @Override
        public void again() { dashed = NEVER; }
    }

    /** A blow answered as it has to be and then, if it says so, a strike of this kind. */
    static final class Answered implements Trial {
        private final Set<Answer> good;
        @Nullable
        private final Move then;
        private long answered = NEVER;
        /** The strike may land a moment before the blow comes. */
        private long struck = NEVER;
        private boolean done;

        Answered(Set<Answer> good, @Nullable Move then) {
            this.good = good;
            this.then = then;
        }

        @Override
        public Outcome see(Sign sign, long now) {
            return switch (sign) {
                case Sign.Blow blow -> blow(blow, now);
                case Sign.Strike strike when strike.move() == then -> strike(strike, now);
                case Sign.Tick tick when answered != NEVER && now - answered > THEN -> fail(Cause.LATE);
                default -> Outcome.NOTHING;
            };
        }

        private Outcome blow(Sign.Blow blow, long now) {
            if (good.contains(blow.answer())) {
                answered = now;
                return then == null || now - struck <= THEN ? meet() : Outcome.CLOSER;
            }
            return fail(switch (blow.answer()) {
                case HURT -> blow.why();
                case AWAY -> Cause.FAR;
                // A guard is a parry that was up too soon.
                case BLOCKED -> good == PARRIES ? Cause.EARLY : null;
                default -> null;
            });
        }

        private Outcome strike(Sign.Strike strike, long now) {
            if (answered == NEVER) {
                struck = strike.landed() ? now : NEVER;
                return Outcome.NOTHING;
            }
            return strike.landed() ? meet() : fail(Cause.FAR);
        }

        private Outcome meet() {
            done = true;
            return Outcome.MET;
        }

        private Outcome fail(@Nullable Cause cause) {
            again();
            return Outcome.failed(cause);
        }

        @Override
        public List<Mark> marks() {
            return then == null ? lights(1, done ? 1 : 0) : lights(2, done ? 2 : answered == NEVER ? 0 : 1);
        }

        @Override
        public void again() { answered = struck = NEVER; }
    }

    static final class StrikeThenRoll implements Trial {
        private boolean done;

        @Override
        public Outcome see(Sign sign, long now) {
            if (sign instanceof Sign.Strike strike && !strike.landed()) return Outcome.failed(Cause.FAR);
            if (!(sign instanceof Sign.Step step) || !step.roll()) return Outcome.NOTHING;
            if (step.since() > STRAIGHT_AFTER) return Outcome.failed(step.since() == Sign.NEVER ? Cause.EARLY : Cause.LATE);
            done = true;
            return Outcome.MET;
        }

        @Override
        public List<Mark> marks() { return lights(1, done ? 1 : 0); }

        @Override
        public void again() {
        }
    }

    /** So many blows, of which some have to be parried and some of those in their very moment. Judged once it cannot change. */
    static final class Round implements Trial {
        private final Mark[] marks;
        private final int parries;
        private final int just;
        private final List<Cause> causes = new ArrayList<>();
        private int seen;

        Round(int blows, int parries, int just) {
            marks = new Mark[blows];
            this.parries = parries;
            this.just = just;
            again();
        }

        @Override
        public Outcome see(Sign sign, long now) {
            if (!(sign instanceof Sign.Blow blow)) return Outcome.NOTHING;
            if (seen == marks.length) again();
            boolean good = PARRIES.contains(blow.answer());
            marks[seen++] = !good ? Mark.MISSED : blow.answer() == Answer.JUST_PARRIED ? Mark.JUST : Mark.DONE;
            if (!good) {
                causes.add(switch (blow.answer()) {
                    case HURT -> blow.why();
                    case BLOCKED -> Cause.EARLY;
                    case AWAY -> Cause.FAR;
                    default -> null;
                });
            }
            long parried = Arrays.stream(marks).filter(mark -> mark == Mark.DONE || mark == Mark.JUST).count();
            if (parried >= parries && Arrays.stream(marks).filter(mark -> mark == Mark.JUST).count() >= just) return Outcome.MET;
            if (seen < marks.length) return good ? Outcome.CLOSER : Outcome.NOTHING;
            return Outcome.failed(parried >= parries ? Cause.EARLY : LessonEngine.usual(causes));
        }

        @Override
        public List<Mark> marks() { return List.of(marks); }

        @Override
        public void again() {
            Arrays.fill(marks, Mark.EMPTY);
            causes.clear();
            seen = 0;
        }
    }

    static final class MarksAndHold implements Trial {
        private static final int MARKS = 3;
        /** Strikes with all of them lit and none held. */
        private static final int LET_GO = 3;

        private int lit;
        private int tapped;
        private boolean done;

        @Override
        public Outcome see(Sign sign, long now) {
            if (sign instanceof Sign.Lit now_) {
                lit = now_.marks();
            } else if (sign instanceof Sign.Strike strike) {
                if (strike.move() == Move.CRITICAL) {
                    done = strike.landed();
                    return done ? Outcome.MET : Outcome.failed(Cause.FAR);
                }
                tapped = lit < MARKS ? 0 : tapped + 1;
                if (tapped >= LET_GO) {
                    tapped = 0;
                    return Outcome.failed(Cause.EARLY);
                }
            }
            return Outcome.NOTHING;
        }

        @Override
        public List<Mark> marks() { return lights(MARKS, done ? MARKS : lit); }

        @Override
        public void again() { tapped = 0; }
    }
}
