package dev.doomforge.lesson.core;

import dev.doomforge.combat.core.Move;
import dev.doomforge.lesson.core.Sign.Answer;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/** What a step asks for. They travel by position: new ones go at the end. */
public enum Goal {
    THREE_IN_A_ROW(() -> new Trials.Series(false, 1)),
    TWO_ON_THE_BEAT(() -> new Trials.Series(true, 1)),
    TWO_SERIES(() -> new Trials.Series(true, 2)),

    OVER_THE_HOLE(Trials.Leap::new),
    DASH_STRIKE(() -> new Trials.Lunge(Move.DASH)),
    THROUGH_AND_STRIKE(() -> new Trials.Answered(Set.of(Answer.THROUGH), Move.DASH)),

    STRIKE_THEN_ROLL(Trials.StrikeThenRoll::new),
    UNDER(() -> new Trials.Answered(Set.of(Answer.UNDER), null)),
    UNDER_AND_STRIKE(() -> new Trials.Answered(Set.of(Answer.UNDER), Move.ROLL)),

    PARRY_ONE(() -> new Trials.Answered(Trials.PARRIES, null)),
    PARRY_TWO_OF_THREE(() -> new Trials.Round(3, 2, 1)),
    HAMMERING(() -> new Trials.Round(3, 3, 0)),

    MARKS_AND_HOLD(Trials.MarksAndHold::new),
    PARRY_AND_CRITICAL(() -> new Trials.Answered(Trials.PARRIES, Move.CRITICAL)),
    BREAK(() -> new Trials.Lunge(Move.FINISHER));

    private final Supplier<Trial> trial;

    Goal(Supplier<Trial> trial) {
        this.trial = trial;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    /** The strip that shows when they pressed: where all there is to learn is the moment. */
    public boolean strip() {
        return switch (this) {
            case TWO_ON_THE_BEAT, TWO_SERIES, PARRY_ONE, PARRY_TWO_OF_THREE, HAMMERING, PARRY_AND_CRITICAL -> true;
            default -> false;
        };
    }

    Trial trial() { return trial.get(); }
}
