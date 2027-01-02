package dev.doomforge.foe.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.bestiary.core.MurkBlows;
import dev.doomforge.candle.core.CandleBlows;
import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.mobility.core.Roll;
import dev.doomforge.rival.core.ArcanistBlows;
import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.ClavoBlows;
import dev.doomforge.rival.core.ClavoRound;
import dev.doomforge.rival.core.ClavoTuning;
import dev.doomforge.rival.core.GormBlows;
import dev.doomforge.rival.core.KnightBlows;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.OrenBlows;
import dev.doomforge.rival.core.OrenTuning;
import dev.doomforge.rival.core.YsraBlows;
import dev.doomforge.rival.core.YsraTuning;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** What every attack of every enemy has to keep to. A new enemy is one more table in {@link #all}. */
class FoeTableTest {
    private static final double REACH = 1.43;
    /** Top of a normal jump, and how tall somebody crouching is. */
    private static final double JUMP = 1.25;
    private static final double CROUCHING = 1.5;
    private static final double BODY = 1.8;
    private static final KnightTuning KNIGHT = KnightTuning.defaults().withNewCore();
    private static final OrenTuning OREN = OrenTuning.defaults().withHighSweep();
    /** What a dash is out of the reach of anything for. */
    private static final int DASH_SAFE = 6;

    private static List<Attack> all() {
        List<Attack> all = new ArrayList<>();
        for (FoeKind kind : FoeKind.values()) {
            all.add(kind.attack(kind.windup(), kind.recovery(), REACH));
            all.add(kind.sweeping(kind.windup(), kind.recovery(), REACH, false));
            all.add(kind.sweeping(kind.windup(), kind.recovery(), REACH, true));
        }
        for (FoeTable table : MurkBlows.TABLES) table.rows().forEach(row -> all.add(row.attack()));
        for (FoeTable table : CandleBlows.TABLES) table.rows().forEach(row -> all.add(row.attack()));
        for (Blow duel : List.of(CandleBlows.CANDLE_DUEL, CandleBlows.SERGEANT_DUEL)) all.add(FaceOff.attack(duel, "feint", n -> 0));
        for (KnightTuning t : List.of(KNIGHT, KnightTuning.defaults(), OREN.knight(), OREN.sworn())) {
            all.addAll(List.of(KnightBlows.chain(t, 3), KnightBlows.strong(t, false), KnightBlows.strong(t, true),
                    KnightBlows.thrust(t), KnightBlows.jab(t), KnightBlows.reply(t)));
        }
        all.addAll(List.of(OrenBlows.four(OREN), OrenBlows.oath(OREN)));
        ArcanistTuning a = ArcanistTuning.defaults();
        all.addAll(List.of(ArcanistBlows.bolt(a), ArcanistBlows.charged(a), ArcanistBlows.palm(a), ArcanistBlows.repulsion(a)));
        all.addAll(List.of(YsraBlows.fan(YsraTuning.defaults()), YsraBlows.dark(YsraTuning.defaults())));
        for (ClavoRound round : ClavoRound.values()) all.add(ClavoBlows.attack(round, ClavoTuning.defaults()));
        GormBlows g = new GormBlows(1);
        all.addAll(List.of(g.stomp(true), g.sweep(true), g.rain(), g.charge()));
        VhalBlows v = new VhalBlows(1);
        all.addAll(v.chains());
        all.addAll(List.of(v.anvil(), v.sweep(), v.slag(), v.charge(), v.shove(), v.thrust(), v.step(4), v.judgement()));
        return all;
    }

    private static BlowShape.Spot spot(double up, double height) { return new BlowShape.Spot(1.2, 0, up, height, 0.3); }

    /** What answers it with both feet on the ground, or leaving it with a normal jump. */
    private static Set<String> answers(Blow blow) {
        Set<String> out = new TreeSet<>();
        if (blow.guardable()) out.add("guard");
        if (blow.parryable()) out.add("parry");
        if (blow.active() <= DASH_SAFE || blow.lunge().charges() || blow.lunge().leaps()
                || blow.shape().kind() == BlowShape.Kind.NONE) out.add("dash");
        return out;
    }

    /** What is wrong with it, by the rules of this chapter. */
    private static List<String> faults(Attack attack) {
        List<String> out = new ArrayList<>();
        Blow before = null;
        for (Blow blow : attack.blows()) {
            if (blow.isFeint()) continue;
            if (blow.windup() < 9) out.add(blow.id() + " warns " + blow.windup());
            if (answers(blow).isEmpty()) out.add(blow.id() + " has no answer");
            if (attack.firm() && before != null && before.recovery() + blow.windup() < 12) out.add(blow.id() + " comes too soon");
            before = blow;
        }
        if (attack.firm() && before != null && before.recovery() < 22) out.add(before.id() + " rests " + before.recovery());
        return out;
    }

    @Test
    void everyAttackIsFair() {
        for (Attack attack : all()) assertEquals(List.of(), faults(attack));
    }

    /** With the rules broken on purpose: otherwise the one above could be saying yes to anything. */
    @Test
    void anUnfairOneIsNoticed() {
        assertEquals(1, faults(Attack.of(Blow.of("quick", 8, 12, 2))).size());
        Blow long_ = new Blow("long", 12, 9, 10, 2, BlowShape.cone(2, 90), 0, Lunge.NONE, BlowPower.UNSTOPPABLE, false, false,
                false, 1, 1);
        assertEquals(1, faults(Attack.of(long_)).size());
        assertEquals(List.of(), faults(Attack.of(Blow.feint("feint", 8), Blow.of("true", 14, 12, 2))));
        assertEquals(List.of(), faults(Attack.of(Blow.of("a", 12, 0, 2), Blow.of("b", 12, 22, 2)).firmly()));
        assertEquals(2, faults(Attack.of(Blow.of("a", 12, 0, 2), Blow.of("b", 11, 21, 2)).firmly()).size());
    }

    @Test
    void theHighSweeps() {
        Set<String> high = new TreeSet<>();
        for (Attack attack : all()) {
            for (Blow blow : attack.blows()) {
                if (BlowCue.of(blow) == BlowCue.SWEEP_HIGH) high.add(blow.id());
            }
        }
        assertEquals(new TreeSet<>(List.of("knight_slash_2", "zombie_wide", "vindicator_second", "wither_sweep", "candle_backhand",
                "sergeant_staff_high", "clavo_high", "clavo_slash_2")), high);
        assertEquals(BlowCue.SWEEP_HIGH, BlowCue.of(OrenBlows.four(OREN).blows().get(1)));
    }

    /** Only a low body goes under them. Neither crouching nor jumping is enough. */
    @Test
    void theyPassOverWhoeverRollsAndNobodyElse() {
        for (Attack attack : all()) {
            for (Blow blow : attack.blows()) {
                if (BlowCue.of(blow) != BlowCue.SWEEP_HIGH) continue;
                assertFalse(blow.shape().catches(spot(0, Roll.LOW_HEIGHT), 1.95), blow.id());
                assertTrue(blow.shape().catches(spot(0, CROUCHING), 1.95), blow.id());
                assertTrue(blow.shape().catches(spot(0, BODY), 1.95), blow.id());
                assertTrue(blow.shape().catches(spot(JUMP, BODY), 1.95), blow.id());
            }
        }
    }

    @Test
    void theirDamageAndTheirWarningsStay() {
        for (FoeKind kind : FoeKind.values()) {
            Attack today = kind.attack(kind.windup(), kind.recovery(), REACH);
            for (boolean wide : new boolean[] {false, true}) {
                Attack now = kind.sweeping(kind.windup(), kind.recovery(), REACH, wide);
                assertEquals(today.blows().size(), now.blows().size());
                for (int i = 0; i < now.blows().size(); i++) {
                    Blow a = today.blows().get(i), b = now.blows().get(i);
                    assertEquals(a.factor(), b.factor());
                    assertEquals(a.damage(), b.damage());
                    assertEquals(a.recovery(), b.recovery());
                    assertEquals(a.windup() + (kind == FoeKind.ZOMBIE && wide ? 2 : 0), b.windup());
                    assertEquals(a.shape().reach(), b.shape().reach());
                    assertFalse(b.sweeping(), "It would hurt a friend standing by, and today it does not.");
                }
            }
        }
        Blow wide = FoeKind.ZOMBIE.sweeping(14, 16, REACH, true).blows().getFirst();
        assertEquals(140, wide.shape().spread());
        assertEquals(16, wide.windup());
        assertEquals(130, FoeKind.WITHER_SKELETON.sweeping(12, 16, REACH, false).blows().getFirst().shape().spread());
    }

    @Test
    void withoutTheSwitchNoneIsHigh() {
        List<Attack> today = new ArrayList<>(List.of(KnightBlows.chain(KnightTuning.defaults(), 3), OrenBlows.four(OrenTuning.defaults()),
                KnightBlows.chain(KNIGHT.withSweep(0), 3)));
        for (FoeKind kind : FoeKind.values()) today.add(kind.attack(kind.windup(), kind.recovery(), REACH));
        for (Attack attack : today) {
            for (Blow blow : attack.blows()) assertFalse(BlowCue.of(blow) == BlowCue.SWEEP_HIGH, blow.id());
        }
        assertEquals(KnightTuning.defaults().withNewCore().slashes().lunge(), KNIGHT.withSweep(0).slashes().lunge());
    }

    /** What he is while he swears does not bring the old numbers back. */
    @Test
    void orenKeepsHisSweepWhileHeSwears() {
        assertEquals(BlowShape.HIGH_SWEEP, OREN.sworn().slashes().sweep());
        assertEquals(OREN.knight().slashes().lock(), OREN.sworn().slashes().lock());
        assertEquals(0, OrenTuning.defaults().sworn().slashes().sweep());
    }

    @Test
    void tablesHaveTheirOwnNames() {
        Set<String> seen = new HashSet<>();
        List<FoeTable> tables = new ArrayList<>(MurkBlows.TABLES);
        tables.addAll(CandleBlows.TABLES);
        for (FoeTable table : tables) {
            assertTrue(seen.add(table.id()), table.id());
            for (FoeTable.Row row : table.rows()) assertTrue(row.from() < row.to() && row.weight() > 0, table.id());
        }
        assertEquals(7, seen.size());
    }

    /** A blow that goes by under the feet of whoever stands high is not even begun. */
    @Test
    void aRowSaysHowHighItGets() {
        FoeTable.Row cut = FoeTable.Row.of(Attack.of(Blow.of("cut", 14, 10, 2.4)), 1, 0);
        assertTrue(cut.getsTo(1.9, 1.95));
        assertFalse(cut.getsTo(3, 1.95));
        assertTrue(FoeTable.Row.of(Attack.of(Blow.of("up", 14, 10, 2.4).shape(BlowShape.cone(3, 90).upTo(6))), 1, 0).getsTo(3, 1.95));
        assertTrue(FoeTable.Row.of(Attack.of(Blow.of("leap", 14, 10, 2.4).shape(BlowShape.contact(0.3))), 1, 0).getsTo(3, 1.95));
        assertTrue(FoeTable.Row.of(Attack.of(Blow.of("shot", 14, 10, 2.4).shape(BlowShape.none())), 1, 0).getsTo(3, 1.95));
        assertFalse(FoeTable.Row.of(Attack.of(Blow.feint("feint", 8), Blow.of("cut", 14, 10, 2.4)), 1, 0).getsTo(3, 1.95));
    }

    @Test
    void aRowIsPossibleFromWhereItsFirstRealBlowReaches() {
        Attack attack = Attack.of(Blow.feint("feint", 8), Blow.of("cut", 14, 10, 2.4));
        assertEquals(2.4 + Blow.STEP - 0.1, FoeTable.Row.of(attack, 1, 30).to(), 1e-9);
        assertEquals(Against.ANY, FoeTable.Row.of(attack, 1, 30).against());
        assertEquals(Against.HIGH, FoeTable.Row.of(attack, 1, 30).against(Against.HIGH).against());
    }
}
