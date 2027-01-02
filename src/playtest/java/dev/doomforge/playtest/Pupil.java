package dev.doomforge.playtest;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Move;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.lesson.LessonView;
import dev.doomforge.lesson.Mould;
import dev.doomforge.lesson.core.Cause;
import dev.doomforge.lesson.core.Goal;
import dev.doomforge.lesson.core.Phase;
import dev.doomforge.mobility.client.MobilityKeys;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;

/**
 * Somebody who does what the lesson that they are in asks for, with the keys and by what is on their own screen, or who does it
 * too soon or too late. {@link #tick} on every tick of the scene.
 */
final class Pupil {
    private final Playtest t;
    /** What they do wrong, or null. */
    @Nullable
    private Cause wrong;
    /** Nothing at all: they only look. */
    private boolean still;

    private int begun = -1;
    /** Ticks since the last thing that they began, and how far they have got in it. */
    private int since;
    private int stage;
    private FoeMove answered;
    /** In the order in which they came. */
    private Phase last;
    private int row = -1;

    Pupil(Playtest t) {
        this.t = t;
    }

    void does(@Nullable Cause wrong) {
        this.wrong = wrong;
        still = false;
    }

    void waits() {
        still = true;
        letGo();
    }

    LessonView view() {
        return t.player() == null ? null : LessonView.of(t.player()).orElse(null);
    }

    Mould mould() {
        List<Mould> all = t.mc.level.getEntitiesOfClass(Mould.class, t.player().getBoundingBox().inflate(30));
        return all.isEmpty() ? null : all.getFirst();
    }

    /** All the keys up. */
    void letGo() {
        Options keys = t.mc.options;
        for (KeyMapping key : List.of(keys.keyUp, keys.keyDown, keys.keyShift, keys.keyJump, keys.keyUse, keys.keyAttack, keys.keySprint,
                MobilityKeys.DASH)) {
            t.release(key);
        }
    }

    void tick() {
        LessonView view = view();
        Mould mould = t.mc.level == null || t.player() == null ? null : mould();
        if (view == null || mould == null) {
            return;
        }
        if (view.phase() != last || view.row() != row) {
            last = view.phase();
            row = view.row();
            begun = -1;
            since = 0;
            stage = 0;
            answered = null;
            letGo();
        }
        look(mould);
        since++;
        if (view.phase() == Phase.PLAY && !still) {
            play(view.goal().orElseThrow(), mould);
        }
    }

    private void look(Mould mould) {
        LocalPlayer player = t.player();
        double x = mould.getX() - player.getX();
        double z = mould.getZ() - player.getZ();
        if (x * x + z * z > 0.3) {
            player.setYRot((float) Math.toDegrees(Math.atan2(z, x)) - 90);
        }
        player.setXRot(8);
    }

    private double away(Mould mould) {
        return Math.hypot(mould.getX() - t.player().getX(), mould.getZ() - t.player().getZ());
    }

    /** Walks to that distance. */
    private boolean at(Mould mould, double blocks) {
        Options keys = t.mc.options;
        double away = away(mould);
        KeyMapping.set(keys.keyUp.getKey(), away > blocks + 0.3);
        KeyMapping.set(keys.keyDown.getKey(), away < blocks - 0.3);
        return Math.abs(away - blocks) <= 0.35;
    }

    private void play(Goal goal, Mould mould) {
        switch (goal) {
            case THREE_IN_A_ROW -> strikes(mould, 9);
            case TWO_ON_THE_BEAT, TWO_SERIES, MARKS_AND_HOLD -> series(mould, goal == Goal.MARKS_AND_HOLD);
            case OVER_THE_HOLE -> leaps(mould);
            case DASH_STRIKE -> dashes(mould);
            case THROUGH_AND_STRIKE -> answers(mould, 4.2, 3, true);
            case STRIKE_THEN_ROLL -> rollsAway(mould);
            // Too late is to be hit: from there the sweep does not reach whoever stands still.
            case UNDER, UNDER_AND_STRIKE -> answers(mould, wrong == Cause.LATE ? 2.6 : 3.9, 2, goal == Goal.UNDER_AND_STRIKE);
            case PARRY_ONE, PARRY_TWO_OF_THREE, HAMMERING -> answers(mould, 2.4, 2, false);
            case PARRY_AND_CRITICAL -> answers(mould, 2.2, 2, true);
            case BREAK -> throw new IllegalStateException("not yet");
        }
    }

    private ComboState combo() {
        return CombatAttachments.data(t.player()).combo;
    }

    private void strikes(Mould mould, int every) {
        if (at(mould, 2) && since >= every) {
            t.tap(t.mc.options.keyAttack);
            since = 0;
        }
    }

    /** One strike after another, each in the middle of its beat, or as soon or as late as they have been told. */
    private void series(Mould mould, boolean holds) {
        ComboState combo = combo();
        if (holds && CombatAttachments.streak(t.player()) >= 3) {
            if (stage == 0) {
                t.press(t.mc.options.keyAttack);
                stage = 1;
            }
            return;
        }
        if (!at(mould, 2)) {
            return;
        }
        if (!combo.active()) {
            if (since >= 14) {
                t.tap(t.mc.options.keyAttack);
                since = 0;
            }
            return;
        }
        if (combo.begun() == begun || combo.move() != Move.CHAIN || combo.spec().beatFrom() <= 0) {
            return;
        }
        long gone = AnimClock.ticks() - combo.hitStart();
        int when = wrong == Cause.EARLY ? 2 : wrong == Cause.LATE ? combo.spec().link() + 1 : combo.spec().beatFrom() + 1;
        if (gone >= when) {
            t.tap(t.mc.options.keyAttack);
            begun = combo.begun();
            since = 0;
        }
    }

    private void leaps(Mould mould) {
        Options keys = t.mc.options;
        double away = away(mould);
        if (away > 7.6) {
            stage = 0;
        }
        if (away > 2.2) {
            KeyMapping.set(keys.keyUp.getKey(), true);
        } else {
            t.release(keys.keyUp);
        }
        if (stage == 0 && since > 12 && away <= (wrong == Cause.EARLY ? 7.9 : 7.3)) {
            if (wrong != Cause.LATE) {
                t.tap(MobilityKeys.DASH);
            }
            stage = 1;
            since = 0;
        } else if (stage == 1 && since == 2 && wrong == null) {
            t.tap(keys.keyJump);
            stage = 2;
        } else if (stage == 1 && since > 20 || stage == 2 && since > 40) {
            stage = 0;
        }
    }

    private void dashes(Mould mould) {
        Options keys = t.mc.options;
        switch (stage) {
            case 0 -> {
                if (at(mould, 5.2) && since > 20) {
                    t.press(keys.keyUp);
                    t.tap(MobilityKeys.DASH);
                    stage = 1;
                    since = 0;
                }
            }
            case 1 -> {
                if (since == (wrong == Cause.LATE ? 24 : 4)) {
                    t.tap(keys.keyAttack);
                    t.release(keys.keyUp);
                    stage = 2;
                    since = 0;
                }
            }
            default -> {
                if (since > 20) {
                    stage = 0;
                    since = 0;
                }
            }
        }
    }

    private void rollsAway(Mould mould) {
        Options keys = t.mc.options;
        switch (stage) {
            case 0 -> {
                if (at(mould, 2) && since > 14) {
                    t.tap(keys.keyAttack);
                    stage = 1;
                    since = 0;
                }
            }
            case 1 -> {
                if (since == (wrong == Cause.LATE ? 30 : 6)) {
                    t.press(keys.keyDown);
                    t.press(keys.keyShift);
                    stage = 2;
                    since = 0;
                }
            }
            default -> {
                if (since == 3) {
                    t.release(keys.keyDown);
                    t.release(keys.keyShift);
                }
                if (since > 30) {
                    stage = 0;
                    since = 0;
                }
            }
        }
    }

    /** To each blow of the Mould, from so far away and so many ticks before it lands, and perhaps with a strike after it. */
    private void answers(Mould mould, double from, int early, boolean strikes) {
        Options keys = t.mc.options;
        FoeMove move = FoeMove.of(mould);
        boolean swings = move != null && !move.staggered() && move.elapsed(mould, 0) <= move.windup() + 4;
        if (answered == null || !swings && since > 24) {
            if (answered != null) {
                answered = null;
                letGo();
            }
            at(mould, from);
        }
        Goal goal = view().goal().orElseThrow();
        if (swings && answered == null) {
            int left = move.windup() - (int) move.elapsed(mould, 0);
            int when = wrong == Cause.EARLY ? 14 : wrong == Cause.LATE ? -1 : early;
            if (left > when) {
                return;
            }
            answered = move;
            since = 0;
            t.release(keys.keyDown);
            t.release(keys.keyUp);
            switch (goal) {
                case THROUGH_AND_STRIKE -> {
                    t.press(keys.keyUp);
                    t.tap(MobilityKeys.DASH);
                }
                case UNDER, UNDER_AND_STRIKE -> {
                    t.press(keys.keyUp);
                    t.press(keys.keyShift);
                }
                default -> t.press(keys.keyUse);
            }
            return;
        }
        if (answered == null) {
            return;
        }
        if (since == 3) {
            t.release(keys.keyShift);
            t.release(keys.keyUp);
        }
        boolean parries = goal == Goal.PARRY_AND_CRITICAL;
        if (since == (parries ? 6 : 5)) {
            t.release(keys.keyUse);
        }
        if (strikes && wrong == null && since == (goal == Goal.THROUGH_AND_STRIKE ? 5 : goal == Goal.UNDER_AND_STRIKE ? 7 : 9)) {
            t.tap(keys.keyAttack);
        }
    }
}
