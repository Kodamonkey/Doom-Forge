package dev.doomforge.combat;

import dev.doomforge.combat.core.WeaponKind;

/**
 * Which guard clip a player shows, the same on both sides. A parry, a stopped blow or a broken guard plays
 * once and then goes on as the raised guard, so it is only taken away when it is over and the guard is down.
 */
public final class GuardPose {
    /** How a side shows a clip: on its own screen, or to everyone watching. */
    public interface Stage {
        void play(String clip);

        void stop(String clip);
    }

    /** What happened to the guard. */
    public enum Moment {
        BLOCK("block", 7), PARRY("parry", 10);

        private final String clip;
        private final int ticks;

        Moment(String clip, int ticks) {
            this.clip = clip;
            this.ticks = ticks;
        }

        public int ticks() {
            return ticks;
        }
    }

    private String shown;
    private WeaponKind shownKind;
    private long busyUntil;

    /** Every tick. {@code striking}: a hit has already taken the place of the clip. */
    public void update(long now, boolean stance, boolean striking, WeaponKind kind, Stage stage) {
        if (shown != null && !striking && now < busyUntil && kind == shownKind) {
            return;
        }
        if (stance && (shown == null || kind != shownKind)) {
            show(CombatClips.guard(kind), kind, stage);
        } else if (!stance && shown != null) {
            stage.stop(shown);
            shown = null;
        }
        busyUntil = now;
    }

    public void moment(long now, Moment moment, WeaponKind kind, Stage stage) {
        show(CombatClips.guard(kind) + "_" + moment.clip, kind, stage);
        busyUntil = now + moment.ticks;
    }

    /** A clip that is not of the guard has taken over. */
    public void forget(Stage stage) {
        if (shown != null) {
            stage.stop(shown);
            shown = null;
        }
    }

    /** The clip on show, or null. */
    public String shown() {
        return shown;
    }

    private void show(String clip, WeaponKind kind, Stage stage) {
        shown = clip;
        shownKind = kind;
        stage.play(clip);
    }
}
