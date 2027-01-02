package dev.doomforge.lesson;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.lesson.core.Cause;
import dev.doomforge.lesson.core.Sign;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.Stance;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;

/** Reads what a pupil does with their hands and feet, a tick at a time, from what the combat already knows of them. */
final class Hands {
    /** With the last strike longer ago than this, a roll does not go with it. */
    private static final int LONG_AGO = 40;
    private static final int MARKS = 3;
    /** Before anything that can happen in a world. */
    private static final long NEVER = -100_000;

    /** A strike of theirs of which nothing has been told yet. */
    private record Strike(Move move, int place, boolean onBeat, @Nullable Cause off) {}

    private final ServerPlayer player;
    private int begun;
    @Nullable
    private Strike open;
    /** Of the one before. */
    private long lastStart = NEVER;
    private int beatFrom;
    /** The press that waits for its turn, and when it was first seen waiting. */
    private int waiting;
    private long waitingSince;

    private long landedAt = NEVER;
    private long dashedAt;
    private long rolledAt = NEVER;
    private long guardedAt = NEVER;
    private boolean rolling;
    private boolean guarding;
    private int marks = -1;
    private boolean moved;

    Hands(ServerPlayer player) {
        this.player = player;
        begun = CombatAttachments.data(player).combo.begun();
        dashedAt = Math.max(NEVER, MobilityAttachments.state(player).lastDashStart());
    }

    long dashedAt() {
        return dashedAt;
    }

    long rolledAt() {
        return rolledAt;
    }

    long guardedAt() {
        return guardedAt;
    }

    /** They began something in the last {@link #read}. */
    boolean moved() {
        return moved;
    }

    List<Sign> read(long now) {
        List<Sign> signs = new ArrayList<>();
        CombatData data = CombatAttachments.data(player);
        moved = false;
        feet(now, signs);
        strikes(data.combo, now, signs);
        boolean up = data.guard.held() || data.guard.stance();
        if (up && !guarding) {
            guardedAt = now;
            moved = true;
        }
        guarding = up;
        int lit = Math.min(MARKS, data.streak.hits() * MARKS
                / Math.max(1, GuardConfig.critical(CombatWeapons.kind(player.getMainHandItem())).streakHits()));
        if (lit != marks) {
            marks = lit;
            signs.add(new Sign.Lit(lit));
        }
        return signs;
    }

    private void feet(long now, List<Sign> signs) {
        long dashed = MobilityAttachments.state(player).lastDashStart();
        boolean rolls = MobilityAttachments.stance(player) == Stance.ROLL;
        if (dashed > dashedAt) {
            dashedAt = dashed;
            signs.add(new Sign.Step(false, sinceLanded(now)));
            moved = true;
        }
        if (rolls && !rolling) {
            rolledAt = now;
            signs.add(new Sign.Step(true, sinceLanded(now)));
            moved = true;
        }
        rolling = rolls;
    }

    private int sinceLanded(long now) {
        return now - landedAt > LONG_AGO ? Sign.NEVER : (int) (now - landedAt);
    }

    private void strikes(ComboState combo, long now, List<Sign> signs) {
        if (combo.begun() != begun) {
            begun = combo.begun();
            open = begin(combo);
            moved = true;
        }
        if (open != null && combo.landed()) {
            if (combo.connected()) {
                landedAt = now;
                tell(true, signs);
            } else if (!combo.cutsOn(now)) {
                tell(false, signs);
            }
        } else if (open != null && !combo.active()) {
            open = null; // Cut before its contact: it was given up for something else.
        }
        if (combo.buffered() && combo.waitingSeq() != waiting) {
            waiting = combo.waitingSeq();
            waitingSince = now;
        }
    }

    private Strike begin(ComboState combo) {
        int place = combo.move() == Move.CHAIN ? Math.max(0, combo.hitIndex()) : 0;
        Cause off = null;
        if (combo.move() == Move.CHAIN && place > 0 && !combo.timed()) {
            off = combo.activeSeq() == waiting && waitingSince - lastStart < beatFrom ? Cause.EARLY : Cause.LATE;
        }
        lastStart = combo.hitStart();
        MoveSpec spec = combo.spec();
        beatFrom = spec == null ? 0 : spec.beatFrom();
        return new Strike(combo.move(), place, combo.timed(), off);
    }

    private void tell(boolean landed, List<Sign> signs) {
        signs.add(new Sign.Strike(open.move, open.place, open.onBeat, open.off, landed));
        open = null;
    }
}
