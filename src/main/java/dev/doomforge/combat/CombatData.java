package dev.doomforge.combat;

import dev.doomforge.combat.core.AfterParry;
import dev.doomforge.combat.core.AskedOpenings;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Footwork;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.Lift;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.ParryGuess;
import dev.doomforge.combat.core.SilentStrike;
import dev.doomforge.combat.core.SilentTrail;
import dev.doomforge.combat.core.SpentStreak;
import dev.doomforge.combat.core.StreakState;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.core.StrikesBegun;
import dev.doomforge.combat.core.ToldPresses;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.UnheardParries;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormRun;
import dev.doomforge.combat.core.twinblades.SecondEdge;
import dev.doomforge.combat.net.CriticalPayload;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.world.phys.Vec3;

/** One player's combo and guard on one side, with what was last seen of the things that cut it short. */
public final class CombatData {
    private static final long LONG_AGO = Long.MIN_VALUE / 2;
    private static final long WHEN_HEARD = Long.MIN_VALUE;
    /** The most that is left to wait after a form that was cut. */
    public static final int FORM_DEBT_TICKS = 10;

    public final ComboState combo = new ComboState();
    public final GuardState guard = new GuardState();
    /** With the new core, what the feet do. */
    public final Footwork feet = new Footwork();
    /** The guard as it is seen. */
    public final GuardPose pose = new GuardPose();
    /** Server only: clients read {@link CombatAttachments#streak}. */
    public final StreakState streak = new StreakState();
    /** Whom the plunge in progress has struck on the way down, by entity number. */
    public final Set<Integer> plungedThrough = new HashSet<>();
    /** What the plunge in progress has been counted for: however many times it strikes, it is one blow. */
    public boolean plungeWore;
    public boolean plungeConnected;
    /** Start of the last dash already taken into account. */
    public long seenDashStart = Long.MIN_VALUE;
    /** Number of casts already taken into account. */
    public int seenCasts;
    /** Number of charges started already taken into account. */
    public int seenCharges;
    /** Server only: where the last dash began, null before the first one, and where it went. */
    @Nullable
    public Vec3 dashFrom;
    public Dir dashDir = Dir.ZERO;
    /** Server only: when that dash counts from for a perfect step, or {@link #WHEN_HEARD} if its player did not say. */
    public long dashMade = WHEN_HEARD;
    /** With the new core, whoever is open and the critical is for, and since when: see {@link CriticalPayload}. */
    public int openFoe = CriticalPayload.NOBODY;
    public long openSince;
    /** Server only, with the new core: the presses that were taken and have not become a strike yet. */
    public final ToldPresses told = new ToldPresses();
    /** On the player's own side, with the new core. */
    public final AskedOpenings askedOpenings = new AskedOpenings();
    /** On the player's own side: whether the streak they see is still theirs to spend. */
    public final SpentStreak spentStreak = new SpentStreak();
    /** On the player's own side. */
    public final StrikesBegun strikesBegun = new StrikesBegun();
    /** With the new core, how long until the next lift. */
    public final Lift lift = new Lift();
    /** Server only: a press that still waits here and is a lift. */
    public int liftSeq = ComboState.NO_PRESS;
    /** Server only: whom the last lift was asked for. */
    public int liftFoe;
    /** Server only: whom their last strike in the air left up there with them. */
    public int heldFoe = -1;
    /** The next silent strikes from afar. */
    public final SilentTrail trail = new SilentTrail();
    /** Whom the silent strike in progress is for, until its contact, and what one asked for now would be; or null. */
    @Nullable
    public Silent silent;
    @Nullable
    public Silent nextSilent;
    /** On the player's own side: whom the kept press is for. */
    public int silentAsked = Silence.NOBODY;
    /** Server only: a blow of now that is no strike of the combo kills in silence. */
    public boolean killsQuietly;
    /** Server only: the streak that the last critical spent. */
    public int spentHits;
    /** On the player's own side: a press that the button gave by staying down in the air. */
    public int slamSeq = ComboState.NO_PRESS;
    /** Kind of weapon last seen in the main hand. */
    public WeaponKind seenKind = WeaponKind.NORMAL;
    /** The clip of the last strike of the combo, for whoever has to stop it. */
    public String shownStrike;

    /** The form of the twin blades branch in progress. */
    public final FormRun form = new FormRun();
    /** Whom the form in progress is for, by entity number, or -1: the counter goes through that one. */
    public int formFoe = -1;
    /** Server only: the form in progress has hurt somebody. What counts once for each form has been counted. */
    public boolean formConnected;
    /** Server only: a form that cannot start yet, for a moment. */
    @Nullable
    public Asked asked;
    /** Server only: what a cut of a form is worth to whoever is being asked about it. */
    @Nullable
    public Worth worth;
    /** Server only: somebody has just thrown a blow of this player back. */
    public boolean turnedBack;
    /** With the double edge: the cuts of the other blade that are still to come. */
    public final SecondEdge second = new SecondEdge();
    /** The hit that the other blade repeats. */
    public MoveSpec secondOf;
    /** The last blow that this player parried or dodged, by the clock of this side, and who gave it. */
    public long defendedAt = LONG_AGO;
    public int defendedBy = -1;

    /** Server only, with the new core: what a parry gives waits here until the player knows of it. */
    public final UnheardParries unheard = new UnheardParries();

    /** Server only, with the new core: what the last parry still gives. */
    public final AfterParry afterParry = new AfterParry();
    /** Server only: a strike asked for after a parry that has not happened here yet, and until when it may wait for it. */
    @Nullable
    public Runnable afterBlow;
    public long afterBlowUntil;
    /** Server only: ticks that the last strike asked for has waited like that. */
    public int waited;
    /** The same on the player's own side, which does not wait for the server to say so. */
    public final ParryGuess parryGuess = new ParryGuess();
    /** On the player's own side: whoever that parry has opened and is not seen open yet, by entity number. */
    public int guessedOpen = ParryGuess.NOBODY;

    /**
     * @param seq   on the server, the press that asks for it
     * @param ticks until the contact, if it takes longer than usual
     */
    public record Silent(int seq, int foe, SilentStrike.Way way, int ticks) {}

    /** @param covered the guard was up when it was asked for */
    public record Asked(Form form, int seq, boolean covered, long at) {}

    /** @param since when the form began */
    public record Worth(Toll toll, long since) {}

    /** A hit of the combo or a form is in progress. */
    public boolean striking() {
        return combo.active() || form.active();
    }

    /** What they do now is a silent strike: nobody begins a blow at them, and it does not take their breath. */
    public boolean silences() {
        return killsQuietly || combo.active() && combo.move() == Move.SILENT && !form.active();
    }

    /** A blow of this one was parried or dodged now. It is worth one counter. */
    public void defended(long now, int by) {
        defendedAt = now;
        defendedBy = by;
    }

    /** Server only, with the new core: a blow of {@code by} is parried now. */
    public UnheardParries.One parried(long now, int by) {
        return unheard.add(now, by, Math.max(combo.activeSeq(), form.seq()), begun(), combo);
    }

    private int begun() {
        return combo.begun() + form.begun();
    }

    /** Server only, with the new core: see {@link UnheardParries#heard}. The counter still counts from the blow. */
    public void heardOfParry(int number, long now) {
        unheard.heard(number, now, begun(), combo).ifPresent(parry -> {
            afterParry.heard(parry.at(), now);
            if (parry.at() >= defendedAt) {
                defended(parry.at(), parry.by());
            }
        });
    }

    /** Server only, with the new core: what the player does now says that they know of their last parry. */
    public void knowsOfParry(long now) {
        if (unheard.newest() != 0) {
            heardOfParry(unheard.newest(), now);
        }
    }

    public void forgetDefence() {
        defendedAt = LONG_AGO;
        defendedBy = -1;
    }

    /** Ends the form in progress before its time: the next strike waits for some of what was left of it. */
    public void cutForm(long now) {
        if (form.active()) {
            int debt = formDebt(now);
            form.stop();
            combo.interrupt(now, debt);
        }
    }

    /** What the form in progress would owe if it were cut now. */
    public int formDebt(long now) {
        return Math.min(form.left(now), FORM_DEBT_TICKS);
    }

    /** Whether something seen now for the first time cuts a form: another kind of weapon, or a spell. */
    public boolean cutsForm(int castCount, WeaponKind kind) {
        return form.active() && (kind != seenKind || castCount != seenCasts);
    }

    public void dashed(Vec3 from, Dir dir) {
        dashFrom = from;
        dashDir = dir;
        dashMade = WHEN_HEARD;
    }

    /** Server only. @param heard when it began here */
    public long dashStart(long heard) {
        return dashMade == WHEN_HEARD ? heard : dashMade;
    }

    /**
     * A dash, a spell or another kind of weapon since the last call cuts the current hit. Call before
     * every press and every tick. A charge cuts it too, even one already given up, but not its recovery.
     */
    public void applyCuts(long lastDashStart, int castCount, int chargeCount, WeaponKind kind) {
        if (kind != seenKind) {
            seenKind = kind;
            combo.loseWeapon();
        }
        if (chargeCount != seenCharges) {
            seenCharges = chargeCount;
            if (combo.active()) {
                combo.loseWeapon();
            }
        }
        boolean dashed = lastDashStart != seenDashStart && lastDashStart != Long.MIN_VALUE;
        boolean cast = castCount != seenCasts;
        seenDashStart = lastDashStart;
        seenCasts = castCount;
        if (dashed || cast) {
            combo.cancel();
        }
    }

    /**
     * The same with the new core, where a spell going out leaves the place in the combo as it was, holding one is up
     * to the flags, and the feet cut by themselves in {@link #moved}.
     */
    public void applyCuts(long now, int castCount, WeaponKind kind, int spellGrace) {
        if (kind != seenKind) {
            seenKind = kind;
            strikeAfterBlow();
            combo.loseWeapon();
        }
        if (castCount != seenCasts) {
            seenCasts = castCount;
            strikeAfterBlow();
            combo.cutBySpell(now, spellGrace);
        }
    }

    /**
     * Server only: the strike that waits after a parry begins now. Before anything else that its player does, which on
     * their own side came after it, and may have cut it.
     */
    public void strikeAfterBlow() {
        Runnable strike = afterBlow;
        afterBlow = null;
        if (strike != null) {
            strike.run();
        }
    }

    /** With the new core: {@link Footwork#moves}. */
    public void moved(MobilityMove move, long now, int dashTicks, int early) {
        if (move == MobilityMove.DASH || move.onlyOnGround()) {
            strikeAfterBlow();
        }
        feet.moves(move, now, dashTicks, early, combo);
    }

    /** The player is on the ground. */
    public void landed() {
        feet.landed();
        combo.grounded();
    }

    /** Minecraft's own jump: always from the ground, that the server may not have seen the player touch. */
    public void jumped(long now) {
        feet.jumped();
        combo.grounded();
        combo.jumped(now);
    }

    /** With the new core: {@link Footwork#keepPlace}. */
    public void keepPlace(long now) {
        feet.keepPlace(now, combo);
    }

    /** With the new core: {@link Footwork#facts}, for whom {@link Openings#aimed} finds. */
    public StrikeChoice.Facts strikeFacts(MoveTable table, boolean open, boolean pays, long now) {
        return feet.facts(table, open, pays, now);
    }
}
