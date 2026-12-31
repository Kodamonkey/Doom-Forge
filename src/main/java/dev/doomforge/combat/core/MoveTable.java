package dev.doomforge.combat.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The strikes that a kind of weapon has, and their numbers. A new kind of weapon is a new table. */
public final class MoveTable {
    private static final double REACH = 3;
    /** Ticks that a sword remembers its place after a spell, over those that any weapon does. */
    private static final int SWORD_SPELL_GRACE = 10;

    /** The same with any weapon. What it does is up to {@link SilentStrike}. */
    private static final MoveSpec SILENT = new MoveSpec(4, 1, 4, 9, 0, 0, 0, SilentStrike.REACH, SilentStrike.ARC,
            List.of(0.75, 0.75, 0.75, 0.75));

    public static final MoveTable SWORD = new MoveTable(SWORD_SPELL_GRACE, Map.ofEntries(
            Map.entry(Move.CHAIN, List.of(
                    sword(3, 1, 4, 7, 0.75f, 0.25f, 8, step(0.5, 3)),
                    sword(3, 1, 4, 7, 0.75f, 0.25f, 8, step(0.5, 3)),
                    sword(5, 1, 6, 10, 1.10f, 0.5f, 12, step(0.8, 5)))),
            Map.entry(Move.DASH, List.of(sword(3, 3, 5, 9, 0.95f, 0.25f, 12, 0.8, 0.8, 0.8, 0.6))),
            Map.entry(Move.ROLL, List.of(sword(3, 2, 5, 8, 0.85f, 0.25f, 10))),
            // The push is only for the one that a click gives on an open rival.
            Map.entry(Move.CRITICAL, List.of(sword(6, 1, 9, 14, 2f, 1f, 60, 0.25, 0.25, 0.25, 0.25, 0.25, 0.25))),
            Map.entry(Move.SLIDE, List.of(new MoveSpec(2, 3, 5, 8, 0.75f, 0.25f, 12, REACH, 180, List.of()))),
            Map.entry(Move.LAUNCH, List.of(sword(4, 2, 7, 11, 0.80f, 0.25f, 0))),
            Map.entry(Move.AIR, List.of(
                    sword(3, 1, 3, 6, 0.65f, 0.25f, 8),
                    sword(3, 1, 4, 7, 0.65f, 0.25f, 8))),
            Map.entry(Move.SLAM, List.of(sword(4, 2, 6, 12, 1.20f, 0.5f, 20))),
            Map.entry(Move.ANSWER, List.of(new MoveSpec(2, 2, 5, 7, 1.10f, 0.25f, 22, REACH, 90, List.of(step(1, 2))))),
            Map.entry(Move.CHARGED, List.of(sword(10, 2, 8, 20, 1.30f, 0.5f, 24))),
            Map.entry(Move.WALL, List.of(new MoveSpec(3, 2, 4, 9, 0.80f, 0.25f, 10, REACH, 140, List.of()))),
            Map.entry(Move.SILENT, List.of(SILENT)),
            Map.entry(Move.THROAT, List.of(sword(4, 3, 6, 11, 1.25f, 0.5f, 20)))));

    private final int spellGrace;
    private final Map<Move, List<MoveSpec>> strikes;

    private MoveTable(int spellGrace, Map<Move, List<MoveSpec>> strikes) {
        this.spellGrace = spellGrace;
        this.strikes = new EnumMap<>(strikes);
    }

    /** What a strike walks before its contact, which only whoever walks forward gets: {@link Advance}. */
    private static Double[] step(double blocks, int windup) {
        Double[] ticks = new Double[windup];
        Arrays.fill(ticks, blocks / windup);
        return ticks;
    }

    private static MoveSpec sword(int windup, int active, int recovery, int link, float damage, float knockback,
            int posture, Double... push) {
        return new MoveSpec(windup, active, recovery, link, damage, knockback, posture, REACH, 100, List.of(push));
    }

    /**
     * @param t        the combo as this kind of weapon plays it today
     * @param critical its critical
     */
    public static MoveTable of(WeaponKind kind, ComboTuning t, HitSpec critical) {
        return switch (kind) {
            case NORMAL -> SWORD;
            case HEAVY -> today(t, critical, 10, 15, new MoveSpec(4, 3, 8, 12, 1f, 0.45f, 22, REACH + t.reachBonus(), 220, List.of()),
                    new MoveSpec(5, 3, 6, 14, 1.10f, 0.45f, 20, REACH + t.reachBonus(), 160, List.of()));
            case LIGHT -> today(t, critical, 4, 6, new MoveSpec(2, 3, 3, 7, 0.9f, 0.1f, 8, REACH + t.reachBonus(), 160, List.of(), 2, 40),
                    new MoveSpec(2, 2, 2, 6, 0.80f, 0.1f, 8, REACH + t.reachBonus(), 140, List.of()));
        };
    }

    /** A weapon with only its low cut and its strike from a wall of its own: the combo and the critical are those of today, with no beat. */
    private static MoveTable today(ComboTuning t, HitSpec critical, int posture, int lastPosture, MoveSpec slide,
            MoveSpec wall) {
        double reach = REACH + t.reachBonus();
        List<MoveSpec> chain = new ArrayList<>();
        for (int i = 0; i < t.hitCount(); i++) {
            chain.add(MoveSpec.of(t.hit(i), i == t.hitCount() - 1 ? lastPosture : posture, reach, t.arcDegrees()));
        }
        return new MoveTable(0, Map.of(Move.CHAIN, List.copyOf(chain), Move.SLIDE, List.of(slide), Move.WALL, List.of(wall), Move.SILENT, List.of(SILENT),
                Move.CRITICAL, List.of(MoveSpec.of(critical, SWORD.spec(Move.CRITICAL, 0).posture(), reach, t.arcDegrees()))));
    }

    /** @param place which of that kind of strike in a row, from 0 */
    public MoveSpec spec(Move move, int place) {
        List<MoveSpec> all = strikes.get(move);
        return all.get(Math.floorMod(place, all.size()));
    }

    /** How many of that kind of strike there are in a row. */
    int count(Move move) { return strikes.getOrDefault(move, List.of()).size(); }

    public Set<Move> moves() { return Collections.unmodifiableSet(strikes.keySet()); }

    /** Hits of the combo on the ground. */
    public int places() { return strikes.get(Move.CHAIN).size(); }

    /** For {@link ComboState#cutBySpell}. */
    public int spellGrace() { return spellGrace; }
}
