package dev.doomforge.rival.core;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;

/** What Clavo does in each round (saga design, enemies, 6). The ids name their poses. */
public final class ClavoBlows {
    /** The sword all the way round over his shoulder, and a slash where a head would be. */
    public static final String HIGH = "clavo_high";
    /** Green: up with both hands, and held there for everybody to see. */
    public static final String GREEN = "clavo_green";
    /** The three of a knight, slower and with more flourish. */
    public static final String SLASH_1 = "clavo_slash_1";
    public static final String SLASH_2 = "clavo_slash_2";
    public static final String SLASH_3 = "clavo_slash_3";

    private static final double REACH = 2.8;
    /** So much longer than the knight's is each warning of the last round. */
    private static final int SLOWER = 6;

    private ClavoBlows() {
    }

    /** Seated he makes none, and this is still the last one. */
    public static Attack attack(ClavoRound round, ClavoTuning t) {
        return switch (round) {
            case UNDER -> Attack.of(Blow.of(HIGH, 20, 30, REACH).shape(BlowShape.cone(REACH, 140).above(BlowShape.HIGH_SWEEP))
                    .damage(t.damage()).advance(1.5));
            case ON_TIME -> Attack.of(Blow.of(GREEN, 24, 40, REACH).shape(BlowShape.cone(REACH, 100)).power(BlowPower.STRONG)
                    .damage(t.damage()).advance(1.5));
            case FINISH, SEATED -> three(t);
        };
    }

    private static Attack three(ClavoTuning t) {
        KnightTuning.Slashes s = KnightTuning.defaults().slashes();
        Blow second = Blow.of(SLASH_2, s.nextWindup() + SLOWER, 0, REACH).damage(t.damage()).advance(1.2).lock(s.lock());
        return Attack.of(
                Blow.of(SLASH_1, s.firstWindup() + SLOWER, 0, REACH).damage(t.damage()).advance(1.8).lock(s.lock()),
                second.shape(second.shape().above(BlowShape.HIGH_SWEEP)),
                Blow.of(SLASH_3, s.nextWindup() + SLOWER, s.recovery(), REACH).damage(t.damage()).advance(1.2).lock(s.lock()));
    }
}
