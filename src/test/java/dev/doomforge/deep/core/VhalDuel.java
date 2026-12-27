package dev.doomforge.deep.core;

import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.StrikeCycle;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.foe.core.WaveRing;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * A whole fight in the hall without the game: the smith's own rules against a player of straw who only knows how to
 * run, jump, dash, parry, strike and drink. Numbers of the player are those of the mod.
 */
final class VhalDuel {
    /** Who fights. Shares go from 0 to 1. */
    record Skill(int reaction, double parries, double slips, double greed, boolean dodges, boolean shoots) {
        /** Reads every warning, half of the time with a parry, and gets one in twelve wrong. */
        static final Skill GOOD = new Skill(6, 0.5, 0.08, 0.02, true, false);
        static final Skill AVERAGE = new Skill(8, 0.3, 0.2, 0.03, true, false);
        /** Never parries and never errs. */
        static final Skill DANCER = new Skill(4, 0, 0, 0, true, false);
        static final Skill MASHER = new Skill(0, 0, 0, 1, false, false);
        /** Stays as far as it can and shoots whenever it can. */
        static final Skill ARCHER = new Skill(6, 0, 0.05, 0, true, true);
    }

    record Result(boolean won, int ticks, double healthLeft, double bossLeft, int drinks, Map<String, Integer> hurtBy,
            int broken, int overlaps) {
        double minutes() { return ticks / 1200.0; }
    }

    private static final class Mark {
        MarkShape shape;
        double x, z, dx, dz;
        int warn, burn, age;
        float damage, bite;
        String name;
    }

    /** A very good bow. */
    private static final double ARROW = 16;
    /** What somebody who slides over iron keeps of their speed each tick. */
    private static final double SLIDE = 0.546;
    private static final double RUN = 0.28;
    private static final double WALK = 0.216;
    private static final int[] SWING_TICKS = {8, 8, 12};
    private static final int[] SWING_LANDS = {3, 3, 5};
    private static final double[] SWING_SHARE = {0.75, 0.75, 1.1};
    private static final double[] JUMP = {0, 0.42, 0.75, 1.0, 1.17, 1.25, 1.24, 1.16, 1.0, 0.75, 0.42, 0};

    private final Skill skill;
    private final Random dice;
    private final double weapon;
    private final double toughness;
    private final VhalTuning tuning = VhalTuning.defaults();
    private final VhalBlows blows;
    private final VhalMind mind;
    private final VhalStages stages = new VhalStages();
    private final VhalPosture posture = new VhalPosture(tuning.posture());
    private final ChannelClock channels = new ChannelClock();
    private final StrikeCycle cycle = new StrikeCycle();
    private final List<Mark> marks = new ArrayList<>();
    private final Map<String, Integer> hurtBy = new HashMap<>();

    private double bx = -4.7, bz, yaw;
    private double boss = 1;
    private boolean charging;
    private boolean struck;
    private int lastImpactAt;
    private int freeAt;
    private int staggerUntil;
    private int breaks;
    private int overlaps;
    private WaveRing wave;
    private double wx, wz;
    private int waveTick;
    private boolean waveHit;
    private double lastGap;
    private Blow echo;
    private int echoAt;
    private double ex, ez, echoYaw;
    /** What is left of his step back from his shadow. */
    private double backX, backZ;
    private int brokenUntil;

    private double px, pz = 10;
    private double health = 20;
    private double stamina = 15;
    private int staminaAt;
    private int dashUntil, safeUntil, dashReady;
    private double dashX, dashZ;
    private int jumped = -100;
    private int parryUntil = -1, parryReady;
    private int swing = -1, swingTick, comboUntil;
    private int streak;
    private int drinkLeft, flask = 4;
    private int invulnerable;
    private int now;
    private int seenBlow = -1, decided = -1;
    private boolean plansParry, slips;
    private int shootAt;

    VhalDuel(Skill skill, long seed, double weapon, int echoLevel) {
        this.skill = skill;
        this.weapon = weapon;
        dice = new Random(seed);
        toughness = EchoRule.defaults().health(echoLevel);
        blows = new VhalBlows(EchoRule.defaults().harm(echoLevel));
        mind = new VhalMind(blows, new Random(seed * 31 + 7));
    }

    Result play(int mostTicks) {
        stages.wake();
        for (now = 0; now < mostTicks && health > 0 && boss > 0; now++) {
            bossTick();
            hazards();
            playerTick();
        }
        return new Result(boss <= 0, now, Math.max(0, health), boss, 4 - flask, hurtBy, breaks, overlaps);
    }

    // The smith.

    private double distance() { return Math.hypot(px - bx, pz - bz); }

    private double up() {
        int t = now - jumped;
        return t >= 0 && t < JUMP.length ? JUMP[t] : 0;
    }

    private void bossTick() {
        VhalStages.Event event = stages.tick(boss);
        if (event == VhalStages.Event.CHANGE) {
            cycle.cut();
            marks.clear();
            wave = null;
            echo = null;
            staggerUntil = 0;
            channels.cool();
            posture.fill();
            bx = -4.7;
            bz = 0;
        } else if (event == VhalStages.Event.CHANGED && stages.phase() == VhalPhase.LIT_FORGE) {
            channels.light();
        }
        if (event == VhalStages.Event.FIGHT || event == VhalStages.Event.CHANGED) {
            mind.onAttackOver(stages.phase(), false);
        }
        if (stages.stage() != VhalStages.Stage.FIGHTING) return;
        posture.tick();
        int pending = cycle.busy() ? pendingImpact() : 0;
        for (Mark m : marks) pending = Math.max(pending, m.warn - m.age);
        if (channels.tick(pending <= ChannelClock.WARN - VhalMind.FIRE_CLEARANCE, dice) && channels.stage() == ChannelClock.Stage.BURN
                && cycle.busy() && cycle.phase() != StrikePhase.RECOVERY && !cycle.blow().guardable()
                && Math.abs(cycle.blow().windup() - cycle.elapsed()) < VhalMind.FIRE_CLEARANCE - 2) {
            overlaps++;
        }
        bx += backX;
        bz += backZ;
        backX *= SLIDE;
        backZ *= SLIDE;
        if (now < staggerUntil) {
            stayOnFloor();
            return;
        }
        if (cycle.busy()) {
            strike();
        } else {
            decide();
        }
        if (stayOnFloor() && charging) cycle.endActive();
    }

    private boolean stayOnFloor() {
        double r = Math.hypot(bx, bz);
        if (r <= 20.8) return false;
        bx *= 20.8 / r;
        bz *= 20.8 / r;
        return true;
    }

    private int pendingImpact() { return lastImpactAt - now; }

    private void decide() {
        VhalMind.Sight sight = new VhalMind.Sight(distance(), swing >= 0, drinkLeft > 0, true, now >= freeAt,
                channels.untilFire(), stages.judgementDue(boss), false);
        VhalMind.Order order = mind.think(stages.phase(), sight);
        double speed = stages.phase() == VhalPhase.LAST_BLADE ? 0.27 : 0.21;
        double d = Math.max(0.01, distance());
        double ux = (px - bx) / d, uz = (pz - bz) / d;
        yaw = Math.atan2(ux, uz);
        if (order.attack() != null) {
            if (order.move() == VhalMind.Move.JUDGEMENT) stages.judge();
            cycle.begin(order.attack());
            lastImpactAt = now + order.attack().lastImpact();
            struck = false;
        } else if (order.walk() == VhalMind.Walk.CLOSE_IN && d > 1.5) {
            bx += ux * speed;
            bz += uz * speed;
        } else if (order.walk() == VhalMind.Walk.BACK) {
            bx -= ux * speed * 0.6;
            bz -= uz * speed * 0.6;
        } else if (order.walk() == VhalMind.Walk.CIRCLE) {
            bx += uz * speed * 0.6 * mind.way();
            bz -= ux * speed * 0.6 * mind.way();
        }
    }

    private void strike() {
        StrikeCycle.Event event = cycle.tick();
        if (event == StrikeCycle.Event.OVER) {
            over(false);
            return;
        }
        if (event == StrikeCycle.Event.NEXT) struck = false;
        Blow blow = cycle.blow();
        if (!cycle.locked()) turn();
        if (cycle.stepping()) {
            double room = Math.max(0, distance() - 1.05);
            double step = Math.min(blow.advance() / Blow.STEP_TICKS, room);
            bx += Math.sin(yaw) * step;
            bz += Math.cos(yaw) * step;
        }
        charging = blow.lunge().charges();
        boolean active = event == StrikeCycle.Event.LANDS || event == StrikeCycle.Event.HITTING;
        if (active && charging) {
            bx += Math.sin(yaw) * blow.lunge().speed();
            bz += Math.cos(yaw) * blow.lunge().speed();
        }
        if (active && !struck && reaches(blow, bx, bz, yaw)) {
            struck = true;
            harm(blow, bx, bz, false);
            if (!cycle.busy()) {
                // Turned back before it touched the floor; but his shadow repeats a parried cut too.
                leaveEcho(blow);
                return;
            }
        }
        if (event == StrikeCycle.Event.LANDS) impact(blow);
    }

    private void impact(Blow blow) {
        double hx = bx + Math.sin(yaw) * VhalBlows.HAMMER_REACH, hz = bz + Math.cos(yaw) * VhalBlows.HAMMER_REACH;
        boolean lit = stages.phase() == VhalPhase.LIT_FORGE;
        if (blow.id().equals(VhalBlows.ANVIL)) {
            wave = new WaveRing(VhalBlows.WAVE_REACH, VhalBlows.WAVE_SPEED);
            wx = hx;
            wz = hz;
            waveTick = 0;
            waveHit = false;
            lastGap = Double.NaN;
            if (lit) fireLine(hx, hz);
        } else if (blow.id().equals(VhalBlows.SWEEP_BACK) && lit) {
            fireLine(bx, bz);
        } else if (blow.id().equals(VhalBlows.SLAG)) {
            for (int i = 0; i < VhalBlows.SLAG_BALLS; i++) {
                Mark m = mark("slag", MarkShape.disc(VhalBlows.SLAG_RADIUS),
                        px + (i == 0 ? 0 : dice.nextGaussian() * 2), pz + (i == 0 ? 0 : dice.nextGaussian() * 2),
                        VhalBlows.SLAG_FALL + i * VhalBlows.SLAG_APART, VhalBlows.EMBERS_TICKS);
                m.damage = blows.slagDamage();
            }
        }
        leaveEcho(blow);
    }

    private void leaveEcho(Blow blow) {
        if (!VhalBlows.leavesEcho(stages.phase(), blow, cycle.index()) || now < brokenUntil) return;
        echo = blow;
        echoAt = now + VhalBlows.ECHO_TICKS;
        ex = bx;
        ez = bz;
        echoYaw = yaw;
        backX = -Math.sin(yaw) * VhalBlows.ECHO_BACK * (1 - SLIDE);
        backZ = -Math.cos(yaw) * VhalBlows.ECHO_BACK * (1 - SLIDE);
    }

    private void fireLine(double x, double z) {
        Mark m = mark("fire", MarkShape.strip(VhalBlows.FIRE_LENGTH, VhalBlows.FIRE_WIDTH), x, z, VhalBlows.FIRE_WARN,
                VhalBlows.FIRE_TICKS);
        m.dx = Math.sin(yaw);
        m.dz = Math.cos(yaw);
        m.damage = blows.fireDamage();
    }

    private Mark mark(String name, MarkShape shape, double x, double z, int warn, int burn) {
        Mark m = new Mark();
        m.name = name;
        m.shape = shape;
        m.x = x;
        m.z = z;
        m.dz = 1;
        m.warn = warn;
        m.burn = burn;
        m.bite = blows.fireDamage();
        marks.add(m);
        return m;
    }

    private void turn() {
        double want = Math.atan2(px - bx, pz - bz);
        double off = Math.IEEEremainder(want - yaw, 2 * Math.PI);
        yaw += Math.clamp(off, -Math.toRadians(30), Math.toRadians(30));
    }

    private void over(boolean cut) {
        cycle.cut();
        charging = false;
        freeAt = now + 10;
        mind.onAttackOver(stages.phase(), cut);
    }

    private boolean reaches(Blow blow, double x, double z, double facing) {
        double dx = px - x, dz = pz - z;
        if (blow.shape().kind() == BlowShape.Kind.CONTACT) return Math.max(Math.abs(dx), Math.abs(dz)) < 0.8 + 0.3 + 0.2;
        BlowShape.Spot spot = new BlowShape.Spot(dx * Math.sin(facing) + dz * Math.cos(facing),
                dx * Math.cos(facing) - dz * Math.sin(facing), up(), 1.8, 0.3);
        return blow.shape().catches(spot, 3.1);
    }

    // What hurts.

    private void hazards() {
        if (wave != null) {
            waveTick++;
            if (wave.over(waveTick)) wave = null;
            else if (!waveHit && wave.touches(waveTick, Math.hypot(px - wx, pz - wz), 0.3, up())) {
                waveHit = true;
                harm(blows.wave(), wx, wz, false);
            }
        }
        if (echo != null && now == echoAt) {
            Blow last = echo;
            echo = null;
            if (reaches(last, ex, ez, echoYaw)) harm(blows.echo(last), ex, ez, true);
        }
        for (Iterator<Mark> it = marks.iterator(); it.hasNext();) {
            Mark m = it.next();
            m.age++;
            if (m.age > m.warn + m.burn) {
                it.remove();
            } else if (m.age >= m.warn && covers(m) && (m.age == m.warn || (m.age - m.warn) % 10 == 0)) {
                burn(m.name, m.age == m.warn ? m.damage : m.bite);
            }
        }
        if (channels.stage() == ChannelClock.Stage.BURN && now % 10 == 0 && up() < MarkShape.HEIGHT
                && HallPlan.third(px, pz) == channels.third()) {
            burn("channels", blows.fireDamage());
        }
    }

    private boolean covers(Mark m) {
        double dx = px - m.x, dz = pz - m.z;
        return m.shape.covers(dx * m.dx + dz * m.dz, dx * m.dz - dz * m.dx, up());
    }

    private void burn(String name, float damage) {
        if (now >= safeUntil) hurt(name, damage);
    }

    private void harm(Blow blow, double x, double z, boolean shadow) {
        if (now < safeUntil) return;
        if (blow.parryable() && now <= parryUntil) {
            streak = 3;
            parryReady = now + 10;
            boolean breaks = posture.parried();
            if (breaks) {
                break_();
            } else if (!shadow) {
                // A parried shadow wears him down, and no more.
                if (cycle.busy()) over(true);
                staggerUntil = now + Math.max(30, blow.recovery());
            }
            return;
        }
        hurt(shadow ? "echo" : blow.id(), blow.damage());
    }

    /** Vesperite armour. Within ten ticks of the last one only a harder blow counts, as in Minecraft. */
    private void hurt(String name, float damage) {
        if (now < invulnerable || damage <= 0) return;
        invulnerable = now + 10;
        double armor = Math.clamp(18 - damage / (2 + 1 / 4.0), 18 / 5.0, 20);
        health -= damage * (1 - armor / 25);
        hurtBy.merge(name, 1, Integer::sum);
        streak = 0;
        swing = -1;
        drinkLeft = 0;
    }

    // The player.

    private boolean open() {
        return now < staggerUntil || cycle.busy() && cycle.phase() == StrikePhase.RECOVERY
                && cycle.index() + 1 >= 1 && cycle.blow().recovery() >= 14;
    }

    private void playerTick() {
        if (now >= staminaAt) stamina = Math.min(15, stamina + 0.15);
        if (now < dashUntil) {
            px += dashX;
            pz += dashZ;
            stay();
            return;
        }
        if (swing >= 0) swingTick();
        if (skill.dodges() && react()) return;
        if (skill.dodges() && leaveFire()) return;
        if (skill.dodges() && leaveShadow()) return;
        double d = distance();
        if (skill.shoots()) {
            shoot(d);
            return;
        }
        if (drinkLeft > 0) {
            if (--drinkLeft == 0) {
                flask--;
                health = Math.min(20, health + 8);
            }
            return;
        }
        boolean calm = stages.stage() != VhalStages.Stage.FIGHTING || d > 8 && !cycle.busy();
        if (skill.dodges() && health < 11 && flask > 0 && calm && swing < 0) {
            drinkLeft = 24;
            return;
        }
        if (stages.stage() != VhalStages.Stage.FIGHTING) return;
        int left = now < staggerUntil ? staggerUntil - now : open() ? cycle.blow().windup() + cycle.blow().recovery() - cycle.elapsed() : 0;
        boolean go = !skill.dodges() || left > 7 || !cycle.busy() && dice.nextDouble() < skill.greed();
        if (go || swing >= 0) {
            if (d > 3.0) move(px + (bx - px), pz + (bz - pz), RUN);
            else if (swing < 0) begin();
        } else {
            boolean hurtNow = health < 11 && flask > 0;
            double want = hurtNow ? 10 : 5.2;
            double ux = (px - bx) / d, uz = (pz - bz) / d;
            double side = 0.6;
            double pull = Math.clamp(want - d, -1, 1);
            move(px + ux * pull + uz * side, pz + uz * pull - ux * side, hurtNow ? RUN : WALK);
        }
    }

    private void begin() {
        swing = now <= comboUntil ? comboHit : 0;
        comboHit = (swing + 1) % 3;
        swingTick = 0;
        critical = streak >= 3 && stamina >= 4;
        if (critical) {
            stamina -= 4;
            staminaAt = now + 20;
            streak = 0;
            swing = 2;
        }
    }

    private int comboHit;
    private boolean critical;

    

    private void swingTick() {
        swingTick++;
        int lands = critical ? 6 : SWING_LANDS[swing];
        if (swingTick == lands && distance() < 3.6 && stages.hurtable()) {
            if (mind.guarding() && !critical) {
                mind.onGuarded();
                if (posture.take(VhalPosture.cost(BlowKind.COMBO, WeaponKind.NORMAL, swing, true))) break_();
                swingTick -= 6;
                streak = 0;
            } else {
                wound(weapon * (critical ? 2.7 : SWING_SHARE[swing]));
                if (critical) {
                    if (posture.take(VhalPosture.cost(BlowKind.CRITICAL, WeaponKind.NORMAL, 0, mind.guarding()))) break_();
                } else {
                    streak++;
                }
            }
        }
        if (swingTick >= (critical ? 16 : SWING_TICKS[swing])) {
            swing = -1;
            comboUntil = now + 10;
        }
    }

    private void break_() {
        if (cycle.busy()) over(true);
        breaks++;
        staggerUntil = brokenUntil = now + VhalPosture.BROKEN_TICKS;
    }

    private void wound(double damage) {
        wound(damage, VhalWounds.share(tuning, open(), now < staggerUntil, VhalWounds.Means.HAND, distance()));
    }

    private void wound(double damage, float share) {
        double armor = Math.clamp(tuning.armor() - damage / 2, tuning.armor() / 5, 20);
        double taken = Math.min(tuning.mostPerHit(), damage * (1 - armor / 25) * share);
        boss = Math.max(stages.floor(), boss - taken / toughness / tuning.health());
    }

    private void shoot(double d) {
        double ux = (px - bx) / d, uz = (pz - bz) / d;
        move(px + ux * (d < 14 ? 1 : 0) + uz, pz + uz * (d < 14 ? 1 : 0) - ux, WALK);
        if (now >= shootAt && stages.hurtable()) {
            shootAt = now + 22;
            wound(ARROW, VhalWounds.share(tuning, open(), now < staggerUntil, VhalWounds.Means.ARROW, d));
        }
    }

    /** Reads the warning of the blow under way and answers when it is about to land. True if it takes the whole tick. */
    private boolean react() {
        Blow blow = cycle.busy() ? cycle.blow() : null;
        int at = blow == null ? -1 : now - cycle.elapsed();
        if (blow != null && at != seenBlow) {
            seenBlow = at;
            plansParry = blow.parryable() && dice.nextDouble() < skill.parries();
            slips = dice.nextDouble() < skill.slips();
        }
        int toImpact = blow == null || cycle.phase() != StrikePhase.WINDUP ? 99 : blow.windup() - cycle.elapsed();
        if (blow != null && blow.shape().kind() != BlowShape.Kind.NONE && cycle.elapsed() >= Math.min(skill.reaction(), blow.windup() - 3) && !slips) {
            boolean near = blow.lunge().charges() || distance() < blow.shape().reach() + blow.advance() + 0.4;
            if (blow.id().equals(VhalBlows.JUDGEMENT)) {
                if (toImpact == 5) jumped = now;
                return false;
            }
            if (near && toImpact <= 3 && toImpact >= 1 && decided != at) {
                if (plansParry && now >= parryReady) {
                    decided = at;
                    parryUntil = now + 5;
                    parryReady = now + 20;
                    swing = -1;
                    drinkLeft = 0;
                    return true;
                }
                if (dash(blow.lunge().charges())) {
                    decided = at;
                    return true;
                }
            }
            if (near && !plansParry && now + toImpact < dashReady + 2 && !blow.lunge().charges()) {
                // Too soon for another dash: out of his reach on foot.
                swing = -1;
                move(px * 2 - bx, pz * 2 - bz, RUN);
                return true;
            }
        }
        if (blow != null && blow.lunge().charges() && cycle.phase() == StrikePhase.ACTIVE && !slips && blow.shape().kind() == BlowShape.Kind.CONTACT
                && distance() < 3.2 && decided != at + 100000) {
            decided = at + 100000;
            return dash(true);
        }
        if (echo != null && echoAt - now == 3 && dice.nextDouble() >= skill.slips()) {
            if (dice.nextDouble() < skill.parries() && now >= parryReady) {
                parryUntil = now + 5;
                parryReady = now + 20;
                swing = -1;
                return true;
            }
            return dash(false);
        }
        if (wave != null && !waveHit && up() == 0) {
            double gap = Math.hypot(px - wx, pz - wz) - 0.3 - wave.radius(waveTick);
            double closing = Double.isNaN(lastGap) ? VhalBlows.WAVE_SPEED : Math.clamp(lastGap - gap, 0.2, 0.85);
            lastGap = gap;
            if (gap < closing * 3 && gap > -0.5 && now >= safeUntil && dice.nextDouble() >= skill.slips()) jumped = now;
        }
        return false;
    }

    /** Away from him and to the side, with eight ticks in which nothing touches. */
    private boolean dash(boolean aside) {
        if (stamina < 3 || now < dashReady) return false;
        stamina -= 3;
        staminaAt = now + 20;
        dashUntil = now + 6;
        safeUntil = now + 8;
        dashReady = now + 15;
        swing = -1;
        drinkLeft = 0;
        double d = Math.max(0.01, distance());
        double ux = (px - bx) / d, uz = (pz - bz) / d;
        double back = aside ? 0.1 : 0.75, side = Math.sqrt(1 - back * back);
        dashX = (ux * back + uz * side) * 0.72;
        dashZ = (uz * back - ux * side) * 0.72;
        return true;
    }

    /** Off the floor that burns or is about to. */
    private boolean leaveFire() {
        boolean third = (channels.stage() == ChannelClock.Stage.WARN || channels.stage() == ChannelClock.Stage.BURN)
                && HallPlan.third(px, pz) == channels.third();
        Mark on = null;
        for (Mark m : marks) {
            if (covers(m) && m.age >= Math.min(8, m.warn - 4)) on = m;
        }
        if (!third && on == null) return false;
        double best = 0, bx2 = px, bz2 = pz;
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            for (double far = 1; far <= 8; far += 1) {
                double x = px + Math.sin(a) * far, z = pz + Math.cos(a) * far;
                if (Math.hypot(x, z) > 21 || Math.hypot(x, z) < 3) continue;
                if (!burns(x, z) && 10 - far > best) {
                    best = 10 - far;
                    bx2 = x;
                    bz2 = z;
                }
            }
        }
        swing = -1;
        drinkLeft = 0;
        move(bx2, bz2, RUN);
        return true;
    }

    /** Too tired to dash through the cut of his shadow: out of its reach on foot. */
    private boolean leaveShadow() {
        double dx = px - ex, dz = pz - ez;
        if (echo == null || stamina >= 3 || Math.hypot(dx, dz) > echo.shape().reach() + 0.5) return false;
        swing = -1;
        drinkLeft = 0;
        move(px + dx, pz + dz, RUN);
        return true;
    }

    /** Whether the floor there burns or is about to. */
    private boolean burns(double x, double z) {
        if ((channels.stage() == ChannelClock.Stage.WARN || channels.stage() == ChannelClock.Stage.BURN)
                && HallPlan.third(x, z) == channels.third()) return true;
        for (Mark m : marks) {
            double dx = x - m.x, dz = z - m.z;
            if (m.shape.covers(dx * m.dx + dz * m.dz, dx * m.dz - dz * m.dx, 0)) return true;
        }
        return false;
    }

    private void move(double x, double z, double speed) {
        double dx = x - px, dz = z - pz, far = Math.hypot(dx, dz);
        if (far > 0.01) {
            double nx = px + dx / far * Math.min(speed, far), nz = pz + dz / far * Math.min(speed, far);
            // Nobody walks into the fire with their eyes open.
            if (skill.dodges() && !burns(px, pz) && burns(px + dx / far * 0.6, pz + dz / far * 0.6)) return;
            px = nx;
            pz = nz;
        }
        stay();
    }

    private void stay() {
        double r = Math.hypot(px, pz);
        if (r > 21) {
            px *= 21 / r;
            pz *= 21 / r;
        }
    }

}
