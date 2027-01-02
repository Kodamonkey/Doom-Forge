package dev.doomforge.lesson.client;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.Move;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.lesson.Mould;
import dev.doomforge.lesson.core.LessonPlan;
import dev.doomforge.lesson.core.Strip;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import net.minecraft.client.player.LocalPlayer;

/**
 * When a press came, next to when it had to. It is measured here, with what this player sees and presses: whoever plays with
 * delay learns their own timing.
 */
final class PressSight {
    private static final int NONE = Integer.MIN_VALUE;

    private Strip strip;
    /** Where the moment goes now, and where the last press fell, or {@link #NONE}. */
    private int now = NONE;
    private int press = NONE;
    private boolean guarding;
    private int waiting;

    void tick(LocalPlayer player, LessonPlan plan) {
        CombatData data = CombatAttachments.data(player);
        now = NONE;
        if (plan == LessonPlan.BEAT) {
            beat(data.combo, AnimClock.ticks());
        } else {
            parry(player, data.guard);
        }
        if (strip != null && (now < strip.first() || now > strip.last())) {
            now = NONE;
        }
    }

    /** @param time of the clock by which this client's own strikes go */
    private void beat(ComboState combo, long time) {
        if (!combo.active() || combo.move() != Move.CHAIN || combo.spec() == null) {
            return;
        }
        if (combo.spec().beatFrom() > 0) {
            strip = Strip.beat(combo.spec().beatFrom(), combo.spec().link());
            now = (int) (time - combo.hitStart());
        }
        if (combo.buffered() && combo.waitingSeq() != waiting) {
            waiting = combo.waitingSeq();
            press = (int) (time - combo.hitStart());
        }
    }

    private void parry(LocalPlayer player, GuardState guard) {
        int steady = Abilities.has(player, Ability.STEADY_PULSE) ? GuardConfig.steadyTicks() : 0;
        strip = Strip.parry(GuardConfig.guard().parryTicks() + steady, GuardState.PERFECT_TICKS);
        Mould mould = LessonClient.mould(player).orElse(null);
        FoeMove move = mould == null ? null : FoeMove.of(mould);
        if (move != null && !move.staggered()) {
            now = (int) move.elapsed(mould, 0) - move.windup();
        }
        boolean up = guard.held() || guard.stance();
        if (up && !guarding && now != NONE) {
            press = now;
        }
        guarding = up;
    }

    void clear() {
        strip = null;
        press = now = NONE;
    }

    Strip strip() {
        return strip;
    }

    boolean moves() {
        return now != NONE;
    }

    float along(float partial) {
        return strip.along(now + partial);
    }

    boolean pressed() {
        return press != NONE;
    }

    int press() {
        return press;
    }
}
