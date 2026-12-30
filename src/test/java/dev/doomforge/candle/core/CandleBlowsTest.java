package dev.doomforge.candle.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.Against;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowCue;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.foe.core.FoeTable;
import dev.doomforge.foe.core.FoeTable.Row;
import dev.doomforge.mobility.core.Roll;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The numbers of the fourth part of the design, as it writes them: warning/rest and damage. */
class CandleBlowsTest {
    private static String said(Soldier who, Attack attack) {
        return attack.blows().stream().map(b -> b.windup() + "/" + b.recovery() + " " + Math.round(who.damage() * b.factor()))
                .collect(Collectors.joining(" + "));
    }

    private static List<String> said(Soldier who, FoeTable table, Against against) {
        return table.rows().stream().filter(row -> row.against() == against).map(row -> said(who, row.attack())).toList();
    }

    @Test
    void theirBodies() {
        assertEquals("24 2", (int) Soldier.CANDLE.health() + " " + (int) Soldier.CANDLE.armor());
        assertEquals("20 0", (int) Soldier.ARCHER.health() + " " + (int) Soldier.ARCHER.armor());
        assertEquals("70 8", (int) Soldier.SERGEANT.health() + " " + (int) Soldier.SERGEANT.armor());
        assertEquals(FoeRank.COMMON, FoeRank.of(Soldier.CANDLE.health(), false));
        assertEquals(FoeRank.COMMON, FoeRank.of(Soldier.ARCHER.health(), false));
        assertEquals(FoeRank.HARD, FoeRank.of(Soldier.SERGEANT.health(), true));
    }

    @Test
    void theCandle() {
        assertEquals(List.of("14/0 6 + 11/16 6"), said(Soldier.CANDLE, CandleBlows.CANDLE, Against.ANY));
        assertEquals(List.of("16/18 4"), said(Soldier.CANDLE, CandleBlows.CANDLE, Against.HIGH));
        assertEquals(List.of("10/12 3"), said(Soldier.CANDLE, CandleBlows.CANDLE, Against.BEHIND));
        List<Blow> two = CandleBlows.CANDLE.rows().getFirst().attack().blows();
        assertEquals(2.6, two.getFirst().shape().reach());
        assertEquals(BlowCue.PLAIN, BlowCue.of(two.getFirst()));
        assertEquals(BlowCue.SWEEP_HIGH, BlowCue.of(two.getLast()));
    }

    @Test
    void theArcher() {
        assertEquals("22/38 5", said(Soldier.ARCHER, CandleBlows.arrow(false)));
        assertEquals("22/18 5", said(Soldier.ARCHER, CandleBlows.arrow(true)));
        assertEquals(60, CandleBlows.arrow(false).blows().getFirst().length());
        assertEquals(40, CandleBlows.arrow(true).blows().getFirst().length());
        assertEquals("12/16 4", said(Soldier.ARCHER, CandleBlows.KNIFE));
    }

    @Test
    void theSergeant() {
        assertEquals(List.of("14/2 8 + 13/20 8", "20/28 11"), said(Soldier.SERGEANT, CandleBlows.SERGEANT, Against.ANY));
        assertEquals(List.of("13/20 8"), said(Soldier.SERGEANT, CandleBlows.SERGEANT, Against.BEHIND));
        List<Blow> staff = CandleBlows.SERGEANT.rows().getFirst().attack().blows();
        assertEquals(List.of(BlowCue.SWEEP_HIGH, BlowCue.SWEEP_LOW), staff.stream().map(BlowCue::of).toList());
        for (Blow blow : staff) assertTrue(blow.guardable() && blow.parryable());
        Blow thrust = CandleBlows.THRUST.blows().getFirst();
        assertEquals(BlowCue.THRUST, BlowCue.of(thrust));
        assertEquals(3.4, thrust.shape().reach());
        assertEquals(BlowPower.UNSTOPPABLE, thrust.power());
        assertFalse(thrust.guardable() || thrust.parryable());
        Blow bell = CandleBlows.BELL.blows().getFirst();
        assertEquals("30/20", bell.windup() + "/" + bell.recovery());
    }

    /** Roll, and then jump: neither of the two does for both. */
    @Test
    void theStaffAsksForTwoAnswers() {
        List<Blow> staff = CandleBlows.SERGEANT.rows().getFirst().attack().blows();
        BlowShape.Spot low = new BlowShape.Spot(1.5, 0, 0, Roll.LOW_HEIGHT, 0.3);
        BlowShape.Spot up = new BlowShape.Spot(1.5, 0, 1, 1.8, 0.3);
        assertFalse(staff.getFirst().shape().catches(low, 1.95));
        assertTrue(staff.getFirst().shape().catches(up, 1.95));
        assertTrue(staff.getLast().shape().catches(low, 1.95));
        assertFalse(staff.getLast().shape().catches(up, 1.95));
    }

    @Test
    void theElbowReachesWhoeverIsBehind() {
        Row elbow = CandleBlows.CANDLE.rows().stream().filter(row -> row.against() == Against.BEHIND).findFirst().orElseThrow();
        assertTrue(elbow.attack().blows().getFirst().shape().catches(new BlowShape.Spot(-1.3, 0, 0, 1.8, 0.3), 1.95));
    }

    /** What it does if they fail is that blow and nothing else. */
    @Test
    void theBlowsOfAFaceOff() {
        assertEquals("14/16 8", said(Soldier.CANDLE, Attack.of(CandleBlows.CANDLE_DUEL)));
        assertEquals("14/20 11", said(Soldier.SERGEANT, Attack.of(CandleBlows.SERGEANT_DUEL)));
        for (Blow blow : List.of(CandleBlows.CANDLE_DUEL, CandleBlows.SERGEANT_DUEL)) assertEquals(BlowPower.STRONG, blow.power());
    }
}
