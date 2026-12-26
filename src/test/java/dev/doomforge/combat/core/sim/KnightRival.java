package dev.doomforge.combat.core.sim;

import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.StrikePosture;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Chance;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.KnightMind;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.PostureTuning;
import dev.doomforge.rival.core.RivalBody;

/**
 * The Rune Knight. Its mind does not know the strikes of the new core yet, so each one is told to it as one that it
 * knows, with the toll that {@link StrikePosture} gives it. Goes away when {@link Hit} carries them.
 *
 * @param lock ticks before the contact at which a blow of steel stops turning
 */
public record KnightRival(KnightTuning tuning, int lock) implements Rival {
    /** Its second slash passes over whoever rolls (nucleo.md, 7). */
    private static final double HIGH = 1.2;

    public KnightRival(KnightTuning tuning) { this(tuning, 2); }

    public static KnightRival defaults() { return new KnightRival(KnightTuning.defaults()); }

    @Override
    public Mind mind(Chance chance, long now) { return new KnightMind(tuning, chance, now); }

    @Override
    public RivalBody body() { return tuning.body(); }

    @Override
    public double away() { return 6; }

    @Override
    public Blow blow(Blow today) {
        Blow blow = today.power().steel() ? today.lock(Math.min(today.lock(), lock)) : today;
        return today.id().equals(KnightBlows.SLASH_2) ? blow.shape(blow.shape().above(HIGH)) : blow;
    }

    @Override
    public Answer answer(Mind mind, Strike s, long now) {
        KnightMind knight = (KnightMind) mind;
        float bare = toll(s, false);
        boolean critical = s.move() == Move.CRITICAL;
        tolls(knight, toll(s, true), bare, knight.tuning().posture().parried());
        Answer answer = knight.answer(new Hit(critical ? BlowKind.CRITICAL : BlowKind.COMBO, s.weapon(), s.place(),
                s.front(), s.age()), now);
        // It takes nothing for a hit on its open body, and the new core sometimes does.
        if (critical || answer.result() != BlowResult.LANDS || answer.dodges() || bare <= 0) return answer;
        int helpless = worn(mind, bare, now);
        return helpless > 0 ? answer.staggered(helpless) : answer;
    }

    @Override
    public int parried(Mind mind, float posture, long now) {
        KnightMind knight = (KnightMind) mind;
        PostureTuning p = knight.tuning().posture();
        tolls(knight, p.guardedCritical(), p.critical(), posture);
        return knight.parried(now);
    }

    @Override
    public int worn(Mind mind, float posture, long now) {
        KnightMind knight = (KnightMind) mind;
        if (knight.broken(now)) return 0;
        tolls(knight, posture, posture, knight.tuning().posture().parried());
        Answer answer = knight.answer(new Hit(BlowKind.CRITICAL, WeaponKind.NORMAL, 0, false, 0), now);
        return knight.broken(now) ? answer.stagger() : 0;
    }

    private static float toll(Strike s, boolean covered) {
        return StrikePosture.of(s.move(), s.spec(), covered, s.timed(), s.repeated(), s.afterParry());
    }

    /** The numbers of {@code MoveTable} already count the kind of weapon. */
    private static void tolls(KnightMind knight, float covered, float bare, float parried) {
        PostureTuning p = knight.tuning().posture();
        PostureTuning now = new PostureTuning(p.max(), p.regenPerSecond(), p.regenDelay(), p.brokenTicks(), covered,
                covered, 1, 1, parried, covered, bare, p.repulsion(), p.bolt(), p.chargedBolt(), p.convergence());
        if (!now.equals(p)) knight.retune(knight.tuning().withPosture(now));
    }
}
