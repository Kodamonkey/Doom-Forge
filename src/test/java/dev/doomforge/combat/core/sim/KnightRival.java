package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.StrikePosture;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.rival.core.KnightMind;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.RivalBody;

/**
 * The Rune Knight, with the numbers it has in the new core.
 *
 * @param lock ticks before the contact at which a blow of steel stops turning
 */
public record KnightRival(KnightTuning tuning, int lock) implements Rival {
    /** Its second slash passes over whoever rolls (nucleo.md, 7). */
    private static final double HIGH = 1.2;

    public KnightRival(KnightTuning tuning) { this(tuning.withHighSweep(HIGH), 2); }

    public static KnightRival defaults() { return new KnightRival(KnightTuning.defaults()); }

    @Override
    public Mind mind(Chance chance, long now) { return new KnightMind(tuning, chance, now); }

    @Override
    public RivalBody body() { return tuning.body(); }

    @Override
    public double away() { return 6; }

    @Override
    public Blow blow(Blow today) {
        return today.power().steel() ? today.lock(Math.min(today.lock(), lock)) : today;
    }

    @Override
    public Answer answer(Mind mind, Strike s, long now) {
        return mind.answer(new Hit(BlowKind.of(s.move()), s.weapon(), s.place(), s.front(), s.age(),
                new Toll(toll(s, true), toll(s, false))), now);
    }

    private static float toll(Strike s, boolean covered) {
        return StrikePosture.of(s.move(), s.spec(), covered, s.timed(), s.repeated());
    }

    @Override
    public int parried(Mind mind, float posture, long now) {
        KnightMind knight = (KnightMind) mind;
        KnightTuning t = knight.tuning();
        knight.retune(t.withPosture(t.posture().withParried(posture)));
        int helpless = knight.parried(now, Parry.NORMAL);
        knight.retune(t);
        return helpless;
    }

    @Override
    public int worn(Mind mind, float posture, long now) {
        KnightMind knight = (KnightMind) mind;
        return knight.broken(now) ? 0 : knight.stepped(now, posture);
    }
}
