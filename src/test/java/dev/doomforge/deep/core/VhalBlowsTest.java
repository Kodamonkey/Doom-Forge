package dev.doomforge.deep.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.WaveRing;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class VhalBlowsTest {
    private static final VhalBlows BLOWS = new VhalBlows(1);
    /** Ticks until somebody answers to the start of an attack. */
    private static final int REACTION = 6;
    private static final double RUN = 0.28;
    private static final double[] JUMP = {0, 0.42, 0.75, 1.0, 1.17, 1.25, 1.24, 1.16, 1.0, 0.75, 0.42, 0};

    private static List<Attack> near() {
        List<Attack> all = new ArrayList<>(BLOWS.chains());
        all.addAll(List.of(BLOWS.anvil(), BLOWS.sweep(), BLOWS.shove(), BLOWS.judgement()));
        return all;
    }

    @Test
    void everyAttackIsAvoidedWithoutParryingFromWhereverItStarts() {
        for (Attack attack : near()) {
            for (double from : new double[] {1.6, 2.5, 3.5, 4.6}) assertTrue(avoidable(attack, from), attack.blows().getFirst().id() + " from " + from);
        }
        for (double from : new double[] {4, 6, 8, 11}) {
            assertTrue(avoidable(BLOWS.charge(), from), "charge from " + from);
            assertTrue(avoidable(BLOWS.thrust(), from), "thrust from " + from);
        }
        for (double from : new double[] {2, 4, 7}) assertTrue(avoidable(BLOWS.step(from), from), "step from " + from);
    }

    @Test
    void standingStillIsNotAvoiding() {
        for (Attack attack : near()) assertFalse(runs(attack, 2.5, null), attack.blows().getFirst().id());
        assertFalse(runs(BLOWS.charge(), 8, null));
        assertFalse(runs(BLOWS.thrust(), 8, null));
        assertFalse(runs(BLOWS.step(5), 5, null));
    }

    @Test
    void overHisAnvilHeReachesAsFarAsIfHeSteppedForward() {
        List<Attack> all = new ArrayList<>(BLOWS.chains());
        all.addAll(List.of(BLOWS.anvil(), BLOWS.sweep(), BLOWS.shove(), BLOWS.step(4)));
        for (Attack attack : all) {
            Attack over = VhalBlows.over(attack);
            assertEquals(attack.blows().size(), over.blows().size());
            for (int i = 0; i < over.blows().size(); i++) {
                Blow open = attack.blows().get(i), across = over.blows().get(i);
                if (open.shape().kind() != BlowShape.Kind.CONE) {
                    assertEquals(open, across);
                    continue;
                }
                assertEquals(0, across.advance(), open.id());
                assertEquals(open.shape().reach() + open.advance(), across.shape().reach(), 1e-9, open.id());
                assertEquals(open.shape().spread(), across.shape().spread(), open.id());
                assertEquals(open.length(), across.length(), open.id());
            }
        }
        assertEquals(BLOWS.charge(), VhalBlows.over(BLOWS.charge()));
    }

    @Test
    void redOnesCannotBeStoppedAndGreyOnesCan() {
        for (Attack attack : List.of(BLOWS.charge(), BLOWS.judgement())) {
            for (Blow blow : attack.blows()) {
                assertEquals(BlowPower.UNSTOPPABLE, blow.power());
                assertFalse(blow.guardable() || blow.parryable());
            }
        }
        for (Attack chain : BLOWS.chains()) {
            for (Blow blow : chain.blows()) assertTrue(blow.guardable() && blow.parryable());
        }
    }

    @Test
    void chainsHaveThreeToFiveCutsWithADifferentRhythm() {
        List<List<Integer>> rhythms = new ArrayList<>();
        for (Attack chain : BLOWS.chains()) {
            assertTrue(chain.blows().size() >= 3 && chain.blows().size() <= 5);
            List<Integer> beats = new ArrayList<>();
            for (int i = 0; i < chain.blows().size(); i++) {
                Blow blow = chain.blows().get(i);
                assertTrue(blow.windup() >= 9 && blow.windup() <= 12);
                beats.add(blow.windup() + (i == 0 ? 0 : chain.blows().get(i - 1).recovery()));
            }
            assertFalse(rhythms.contains(beats));
            rhythms.add(beats);
        }
    }

    @Test
    void afterEachAttackThereIsTimeToAnswer() {
        for (Attack attack : near()) {
            if (attack.blows().getFirst().id().equals(VhalBlows.SHOVE)) continue;
            assertTrue(attack.blows().getLast().recovery() >= 24);
        }
    }

    @Test
    void theJudgementIsJumpedAndReachesTheWholeHall() {
        BlowShape shape = BLOWS.judgement().blows().getFirst().shape();
        assertTrue(shape.catches(new BlowShape.Spot(0, 44, 0, 1.8, 0.3), 3.1));
        assertFalse(shape.catches(new BlowShape.Spot(3, 0, 1.0, 1.8, 0.3), 3.1));
    }

    @Test
    void theEchoRepeatsTheSameCut() {
        Blow cut = BLOWS.chains().getFirst().blows().getLast();
        Blow echo = BLOWS.echo(cut);
        assertEquals(cut.shape(), echo.shape());
        assertEquals(cut.damage(), echo.damage());
        assertEquals(VhalBlows.ECHO_TICKS, echo.windup());
        assertTrue(echo.parryable());
    }

    @Test
    void onlyTheLastCutOfAChainLeavesAnEcho() {
        for (Attack chain : BLOWS.chains()) {
            int last = chain.blows().size() - 1;
            for (int i = 0; i <= last; i++) {
                assertEquals(i == last, VhalBlows.leavesEcho(VhalPhase.LAST_BLADE, chain.blows().get(i), i));
            }
        }
        assertFalse(VhalBlows.leavesEcho(VhalPhase.LIT_FORGE, BLOWS.sweep().blows().get(1), 1));
        assertFalse(VhalBlows.leavesEcho(VhalPhase.LAST_BLADE, BLOWS.step(4).blows().get(1), 1));
    }

    /** His body is 1.6 wide: apart by more than that, one does not hide in the other. */
    @Test
    void heDoesNotStandInsideHisEcho() {
        assertTrue(VhalBlows.ECHO_BACK > 1.8);
        for (Attack chain : BLOWS.chains()) assertTrue(chain.blows().getLast().recovery() > VhalBlows.ECHO_TICKS);
    }

    @Test
    void hisStrengthMultipliesEverything() {
        VhalBlows strong = new VhalBlows(2);
        assertEquals(2 * BLOWS.anvil().blows().getFirst().damage(), strong.anvil().blows().getFirst().damage());
        assertEquals(2 * BLOWS.wave().damage(), strong.wave().damage());
        assertEquals(2 * BLOWS.fireDamage(), strong.fireDamage());
    }

    /** Some way of moving, found by trying, comes out unhurt. */
    private static boolean avoidable(Attack attack, double from) {
        Random dice = new Random(7);
        for (int i = 0; i < 4000; i++) {
            if (runs(attack, from, dice)) return true;
        }
        return false;
    }

    /** One try with the shared strike cycle: true if nothing touches. Without dice the player stands there. */
    private static boolean runs(Attack attack, double from, Random dice) {
        StrikeCycle cycle = new StrikeCycle();
        cycle.begin(attack);
        double bx = 0, bz = 0, yaw = 0, px = 0, pz = from;
        double heading = 0;
        int dashReady = REACTION, dashUntil = -1, safeUntil = -1, jumped = -100, turnAt = REACTION;
        int stamina = 15;
        WaveRing wave = null;
        double wx = 0, wz = 0;
        int waveTick = 0;
        for (int now = 1; now < 200; now++) {
            StrikeCycle.Event event = cycle.tick();
            Blow blow = cycle.blow();
            if (blow == null && wave == null) return true;
            if (blow != null) {
                double off = Math.IEEEremainder(Math.atan2(px - bx, pz - bz) - yaw, 2 * Math.PI);
                if (!cycle.locked()) yaw += Math.clamp(off, -Math.toRadians(30), Math.toRadians(30));
                boolean active = event == StrikeCycle.Event.LANDS || event == StrikeCycle.Event.HITTING;
                double step = active && blow.lunge().charges() ? blow.lunge().speed()
                        : cycle.stepping() ? Math.clamp(Math.hypot(px - bx, pz - bz) - 1.05, 0, blow.advance() / Blow.STEP_TICKS) : 0;
                bx += Math.sin(yaw) * step;
                bz += Math.cos(yaw) * step;
                double dx = px - bx, dz = pz - bz;
                int air = now - jumped;
                double up = air >= 0 && air < JUMP.length ? JUMP[air] : 0;
                boolean touched = blow.shape().kind() == BlowShape.Kind.CONTACT
                        ? Math.max(Math.abs(dx), Math.abs(dz)) < 1.3
                        : blow.shape().catches(new BlowShape.Spot(dx * Math.sin(yaw) + dz * Math.cos(yaw),
                                dx * Math.cos(yaw) - dz * Math.sin(yaw), up, 1.8, 0.3), 3.1);
                if (active && touched && now >= safeUntil) return false;
                if (event == StrikeCycle.Event.LANDS && blow.id().equals(VhalBlows.ANVIL)) {
                    wave = new WaveRing(VhalBlows.WAVE_REACH, VhalBlows.WAVE_SPEED);
                    wx = bx + Math.sin(yaw) * VhalBlows.HAMMER_REACH;
                    wz = bz + Math.cos(yaw) * VhalBlows.HAMMER_REACH;
                }
            }
            if (wave != null) {
                waveTick++;
                int air = now - jumped;
                double up = air >= 0 && air < JUMP.length ? JUMP[air] : 0;
                if (wave.touches(waveTick, Math.hypot(px - wx, pz - wz), 0.3, up) && now >= safeUntil) return false;
                if (wave.over(waveTick)) wave = null;
            }
            if (dice == null || now < REACTION) continue;
            if (now >= turnAt && now >= dashUntil) {
                heading = dice.nextDouble() * 2 * Math.PI;
                turnAt = now + 3 + dice.nextInt(20);
            }
            if (now >= dashReady && stamina >= 3 && dice.nextInt(10) == 0) {
                dashUntil = now + 6;
                safeUntil = now + 8;
                dashReady = now + 15;
                stamina -= 3;
            }
            if (now - jumped >= JUMP.length && dice.nextInt(12) == 0) jumped = now;
            double speed = now < dashUntil ? 0.72 : RUN;
            px += Math.sin(heading) * speed;
            pz += Math.cos(heading) * speed;
        }
        return true;
    }
}
