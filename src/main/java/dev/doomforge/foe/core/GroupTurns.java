package dev.doomforge.foe.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Who of all that attack one player may strike now (fights design, 8.3). A turn is a loan: whoever stops asking for
 * it loses it, so that a monster that dies, is unloaded or forgets its target never keeps one.
 */
public final class GroupTurns {
    /**
     * @param slots       turns there are
     * @param impactGap   ticks between the blows of two different attackers
     * @param restTicks   how long whoever has just attacked lets the others go first
     * @param arriveTicks how long it may take to get within reach
     */
    public record Tuning(int slots, int impactGap, int restTicks, int arriveTicks) {}

    /** Further away than this a turn is lost. */
    public static final double LOSE_AT = 10;
    /** Once somebody has found no way up, it has to be said again within so many ticks. */
    public static final int LOOKS_UP_AGAIN = 30;
    /** How long whoever can answer from below keeps the others there. */
    public static final int ANSWERED = 40;
    /** The group stands that long under somebody it cannot reach. */
    private static final int STANDS_BELOW = 60;
    /** A face-off is somebody's only while they go on saying so. */
    static final int RESERVED = 2;
    private static final int LOAN_TICKS = 5;
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** Blocks nearer that a tick of waiting is worth: after two seconds, whoever is outside goes before the ones inside. */
    private static final double PATIENCE = 0.08;

    private static final class Member {
        double distance;
        double angle;
        long asked;
        boolean holds;
        boolean always;
        long since;
        long restUntil;
        /** Since when it has had no turn. */
        long waits;
    }

    /** First and last tick on which an attack under way hits. */
    private record Impacts(long first, long last) {}

    private final Map<Integer, Member> members = new HashMap<>();
    private final Map<Integer, Impacts> impacts = new HashMap<>();
    private long settled = Long.MIN_VALUE;
    private long unreachableUntil = Long.MIN_VALUE;
    private int slots;
    private long belowSince = NEVER;
    private long belowAt = NEVER;
    private long answeredUntil = NEVER;
    private int duellist;
    private long reservedUntil = NEVER;
    private final Map<Integer, Long> backUntil = new HashMap<>();

    /**
     * Asks for the turn, or keeps it. Call it on every tick on which the monster wants to attack.
     *
     * @param angle   where it stands around the player, in degrees
     * @param arrived it is within reach, so it does not matter how long it has had the turn
     * @return whether it has the turn
     */
    public boolean ask(int id, double distance, double angle, boolean arrived, long now, Tuning tuning) {
        settle(now, tuning);
        Member m = members.computeIfAbsent(id, k -> {
            Member fresh = new Member();
            fresh.waits = now;
            return fresh;
        });
        m.distance = distance;
        m.angle = angle;
        m.asked = now;
        if (arrived) m.since = now;
        return m.holds && !barred(id, now);
    }

    /** For a rival: it always has one of the turns, and the others share what is left. Call it on every tick. */
    public void claim(int id, double distance, double angle, long now, Tuning tuning) {
        ask(id, distance, angle, true, now, tuning);
        Member m = members.get(id);
        m.always = true;
        m.holds = true;
    }

    private void settle(long now, Tuning tuning) {
        if (settled == now) return;
        settled = now;
        slots = tuning.slots();
        backUntil.values().removeIf(until -> now >= until);
        members.values().removeIf(m -> now - m.asked > LOAN_TICKS && now >= m.restUntil);
        impacts.values().removeIf(i -> i.last() + tuning.impactGap() < now);
        int free = slots;
        for (Member m : members.values()) {
            if (!m.holds) continue;
            boolean late = !m.always && now - m.since > tuning.arriveTicks();
            if (now - m.asked > LOAN_TICKS || m.distance > LOSE_AT || late) {
                m.holds = false;
                m.always = false;
                m.waits = now;
                m.restUntil = now + tuning.restTicks();
            } else {
                free--;
            }
        }
        for (; free > 0; free--) {
            Member next = next(now);
            if (next == null) return;
            next.holds = true;
            next.since = now;
        }
    }

    /** The nearest of those waiting, and waiting brings nearer. Whoever has just attacked goes last. */
    private Member next(long now) {
        Member best = null;
        for (Member m : members.values()) {
            if (m.holds || now - m.asked > 1 || m.distance > LOSE_AT) continue;
            if (best == null || resting(m, now) != resting(best, now) ? best == null || resting(best, now)
                    : merit(m, now) < merit(best, now)) {
                best = m;
            }
        }
        return best;
    }

    private static double merit(Member m, long now) { return m.distance - PATIENCE * (now - m.waits); }

    private static boolean resting(Member m, long now) { return now < m.restUntil; }

    /** Its attack ended or was cut: somebody else's turn. */
    public void release(int id, long now, int restTicks) {
        Member m = members.get(id);
        if (m != null && !m.always) {
            m.holds = false;
            m.waits = now;
            m.restUntil = now + restTicks;
        }
    }

    public boolean holds(int id) {
        Member m = members.get(id);
        return m != null && m.holds;
    }

    /** Has the turn and has asked for it lately. */
    public boolean holds(int id, long now) {
        Member m = members.get(id);
        return m != null && m.holds && now - m.asked <= LOAN_TICKS;
    }

    /** It wants to attack and all the turns are taken by others. */
    public boolean mustWait(int id, long now) {
        Member me = members.get(id);
        if (me == null || now - me.asked > LOAN_TICKS) return false;
        if (barred(id, now)) return true;
        if (me.holds) return false;
        int taken = 0;
        for (Member m : members.values()) {
            if (m.holds) taken++;
        }
        return taken >= slots;
    }

    /** Whether an attack that hits from {@code first} to {@code last} keeps its distance from everybody else's. */
    public boolean fits(int id, long first, long last, int gap) {
        for (Map.Entry<Integer, Impacts> other : impacts.entrySet()) {
            Impacts i = other.getValue();
            if (other.getKey() != id && first < i.last() + gap && last > i.first() - gap) return false;
        }
        return true;
    }

    /** The player has a face-off with this one, now: nobody else begins a blow. Call it on every tick of it. */
    public void reserve(int id, long now) {
        duellist = id;
        reservedUntil = now + RESERVED;
    }

    public void free(int id) {
        if (id == duellist) reservedUntil = NEVER;
    }

    /** It gives ground until then. */
    public void stepBack(int id, long until) { backUntil.put(id, until); }

    public boolean stepsBack(int id, long now) { return now < backUntil.getOrDefault(id, NEVER); }

    /** It may not begin a blow, whoever has the turn. */
    public boolean barred(int id, long now) { return id != duellist && now <= reservedUntil || stepsBack(id, now); }

    /** Nobody else's attack is under way. */
    public boolean quiet(int id, long now) {
        return impacts.entrySet().stream().allMatch(other -> other.getKey() == id || other.getValue().last() < now);
    }

    public void started(int id, long first, long last) { impacts.put(id, new Impacts(first, last)); }

    /** The attack was cut: only what has already hit still counts. */
    public void cut(int id, long now) {
        impacts.computeIfPresent(id, (k, i) -> i.first() > now ? null : new Impacts(i.first(), Math.min(i.last(), now)));
    }

    /** Somebody has found no way to the player; nobody walks around for a while. */
    public void unreachable(long until) { unreachableUntil = Math.max(unreachableUntil, until); }

    public boolean reachable(long now) { return now >= unreachableUntil; }

    /** Somebody has looked for a way up to a player who stands high, and there is none. */
    public void noWayUp(long now) {
        if (now - belowAt > LOOKS_UP_AGAIN) belowSince = now;
        belowAt = now;
    }

    /** Somebody has a blow that gets up there. */
    public void answersUp(long now) { answeredUntil = now + ANSWERED; }

    /** Nobody can do anything to them up there: better to wait out of their reach. */
    public boolean covers(long now) {
        return now - belowAt <= LOOKS_UP_AGAIN && now - belowSince >= STANDS_BELOW && now > answeredUntil;
    }

    /** How many of those waiting are nearer. */
    public int rank(int id) {
        Member me = members.get(id);
        if (me == null) return 0;
        int nearer = 0;
        for (Map.Entry<Integer, Member> other : members.entrySet()) {
            Member m = other.getValue();
            if (m.holds || m.asked < settled - 1 || other.getKey() == id) continue;
            if (m.distance < me.distance || m.distance == me.distance && other.getKey() < id) nearer++;
        }
        return nearer;
    }

    /**
     * Which way round the player leads away from the neighbour that is closest in angle: 1 for growing angles, -1 for
     * the other way, 0 if nobody is near.
     */
    public int away(int id, double closerThan) {
        Member me = members.get(id);
        if (me == null) return 0;
        double nearest = closerThan;
        int way = 0;
        for (Map.Entry<Integer, Member> other : members.entrySet()) {
            Member m = other.getValue();
            if (other.getKey() == id || m.asked < settled - 1) continue;
            double apart = wrap(me.angle - m.angle);
            if (Math.abs(apart) < nearest) {
                nearest = Math.abs(apart);
                way = apart > 0 || apart == 0 && id > other.getKey() ? 1 : -1;
            }
        }
        return way;
    }

    /** Ids of those that have a turn, for tests and for looking into it. */
    public List<Integer> holders() {
        List<Integer> out = new ArrayList<>();
        members.forEach((id, m) -> {
            if (m.holds) out.add(id);
        });
        return out;
    }

    private static double wrap(double degrees) {
        double d = degrees % 360;
        return d >= 180 ? d - 360 : d < -180 ? d + 360 : d;
    }
}
