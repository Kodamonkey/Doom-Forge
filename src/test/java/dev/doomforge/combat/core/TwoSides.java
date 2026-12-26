package dev.doomforge.combat.core;

import dev.doomforge.foe.core.Opening;
import dev.doomforge.mobility.core.JumpGrace;
import dev.doomforge.mobility.core.MobilityMove;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.TreeMap;

/**
 * One player with a sword, played on their own machine and on the server at the same time, with some ticks of delay
 * between both. Each side runs the rules of the game on its own state and only hears of the other by messages. What
 * comes out is what each one played: with a steady delay it has to be the same.
 */
final class TwoSides {
    static final int DASH_TICKS = 6;
    static final float CRITICAL_COST = 4, LATE = 0.3f;
    static final double REACH = 4.5, SLACK = 2;
    /** Ticks more that a body still looks staggered to the client. */
    private static final int SEEN_LONGER = 2, NOBODY = -1;
    private static final long NEVER = -1000;
    private static final ComboTuning T = ComboTuning.defaults();
    private static final CriticalTuning CRITICAL = CriticalTuning.defaults();
    private static final MoveTable SWORD = MoveTable.SWORD;

    /** One that can be opened. {@code told} is what the client knows of it. */
    static final class Rival {
        final double distance;
        final Opening opening = new Opening();
        long toldUntil = NEVER, toldAt = NEVER;
        Rival(double distance) { this.distance = distance; }
    }

    private record Message(long at, int order, Runnable job) {}

    final Map<Integer, Rival> rivals = new LinkedHashMap<>();
    /** "CRITICAL -1 at 7": every strike that started, by the clock of the client. */
    final List<String> shown = new ArrayList<>(), played = new ArrayList<>();
    /** The rivals whose opening was used up, one for each critical that was paid for. */
    final List<Integer> spent = new ArrayList<>();
    /** The numbers of what the server refused or stopped. */
    final List<Integer> refused = new ArrayList<>();
    float clientStamina = 15, serverStamina = 15;
    int aimed = 1;

    private final int up, down;
    private final PriorityQueue<Message> toServer = queue(), toClient = queue();
    private final Map<Integer, List<Runnable>> keys = new TreeMap<>(), world = new TreeMap<>();
    private final ComboState client = new ComboState(), server = new ComboState();
    private final Footwork clientFeet = new Footwork(), serverFeet = new Footwork();
    private final AskedOpenings asked = new AskedOpenings();
    private final StreakState streak = new StreakState();
    private int streakShown, sent, seq, openFoe, offset, airTicks, serverAirTicks;
    private long now, lastEnd = -100, openSince;
    private boolean clicked, down_, held, aloft, serverAloft;

    TwoSides(int up, int down) {
        this.up = up;
        this.down = down;
        rivals.put(1, new Rival(2));
    }

    private static PriorityQueue<Message> queue() {
        return new PriorityQueue<>((a, b) -> a.at != b.at ? Long.compare(a.at, b.at) : a.order - b.order);
    }

    // What happens.

    TwoSides rival(int id, double distance) { rivals.put(id, new Rival(distance)); return this; }
    TwoSides aims(int id) { aimed = id; return this; }
    TwoSides stamina(float amount) { clientStamina = serverStamina = amount; return this; }
    TwoSides click(int... ticks) {
        for (int t : ticks) key(t, () -> { clicked = true; held = false; });
        return this;
    }
    /** The button goes down and stays there. */
    TwoSides hold(int t) { return key(t, () -> { clicked = true; down_ = true; }); }
    TwoSides release(int t) { return key(t, () -> down_ = false); }
    TwoSides aims(int t, int id) { return key(t, () -> aimed = id); }
    TwoSides dash(int t) {
        return key(t, () -> {
            clientFeet.moves(MobilityMove.DASH, now, DASH_TICKS, 0, client);
            tell(() -> serverFeet.moves(MobilityMove.DASH, now, DASH_TICKS, 2, server));
        });
    }
    TwoSides guard(int t) {
        return key(t, () -> {
            client.cutByGuard(now);
            tell(() -> server.cutByGuard(now));
        });
    }
    /** In the air from this tick until that one. */
    TwoSides air(int from, int to) { return key(from, () -> aloft = true).key(to, () -> aloft = false); }
    /** Just off an edge: Minecraft's own jump, which the server does not see by itself. */
    TwoSides lateJump(int t) {
        return key(t, () -> {
            assertTrue(JumpGrace.offTheEdge(airTicks, -0.1, clientFeet.jumping()), "off the edge");
            clientFeet.jumped();
            tell(() -> {
                if (serverAloft && JumpGrace.believed(serverAirTicks, serverFeet.jumping(), T.serverSlackTicks())) serverFeet.jumped();
            });
        });
    }
    /** On the server, by the clock of the client as if there were no delay on the way back. */
    TwoSides opens(int t, int id, int ticks) {
        world.computeIfAbsent(t, k -> new ArrayList<>()).add(() -> open(id, ticks));
        return this;
    }
    TwoSides streak(int t) {
        world.computeIfAbsent(t, k -> new ArrayList<>()).add(() -> { streak.charge(now, CRITICAL); showStreak(); });
        return this;
    }

    private TwoSides key(int t, Runnable job) {
        keys.computeIfAbsent(t, k -> new ArrayList<>()).add(job);
        return this;
    }

    private void tell(Runnable job) { toServer.add(new Message(now + up, sent++, job)); }

    private void answer(Runnable job) { toClient.add(new Message(now + down, sent++, job)); }

    // Time.

    TwoSides play(int last) {
        for (long t = -40; t <= last + up; t++) {
            now = t;
            if (t <= last) clientTick();
            serverTick();
        }
        return this;
    }

    private void hear(PriorityQueue<Message> box) {
        while (!box.isEmpty() && box.peek().at <= now) box.poll().job.run();
    }

    // The player's machine.

    private void clientTick() {
        hear(toClient);
        keys.getOrDefault((int) now, List.of()).forEach(Runnable::run);
        airTicks = aloft ? airTicks + 1 : 0;
        if (!aloft) clientFeet.landed();
        boolean flies = aloft;
        tell(() -> serverAloft = flies);
        clientFeet.keepPlace(now, client);
        Set<ComboFlag> flags = flags(clientFeet);
        Rival rival = rivals.get(aimed);
        boolean open = now < rival.toldUntil + SEEN_LONGER && rival.distance <= REACH && !asked.has(aimed, rival.toldAt);
        Click click = Click.of(clientFeet.facts(SWORD, open, clientStamina >= CRITICAL_COST, now));
        boolean asks = click.critical() && (clicked || client.buffered());
        if (!clicked) {
            client.choose(click.strike().move());
        } else if (click.press(client, now, ++seq, flags, SWORD, T)) {
            StrikeOrder order = client.order();
            int number = seq;
            tell(() -> pressed(number, order));
        }
        clicked = false;
        if (!down_) held = false; else if (client.active()) held = client.move() != Move.CRITICAL;
        boolean wanted = held && (client.active() || now - lastEnd <= 5) && streakShown >= CRITICAL.streakHits()
                && clientStamina >= CRITICAL_COST;
        client.awaitCritical(asks || wanted ? SWORD.spec(Move.CRITICAL, 0) : null, seq + 1, asks);
        List<ComboEvent> events = client.tick(now, flags, T, false);
        for (ComboEvent e : events) {
            switch (e.type()) {
                case STARTED -> {
                    shown.add(e.move() + " " + e.hit() + " at " + now);
                    clientFeet.struck(e.move());
                    if (e.critical()) {
                        clientStamina -= CRITICAL_COST;
                        seq = e.seq();
                        int number = seq, instead = instead(events), foe = open ? aimed : NOBODY;
                        long since = rival.toldAt;
                        asked.ask(foe, since, number);
                        tell(() -> asked(number, instead, foe, since));
                    } else {
                        held = down_;
                    }
                }
                case ENDED -> lastEnd = now;
                default -> { }
            }
        }
    }

    private static int instead(List<ComboEvent> events) {
        return events.stream().filter(e -> e.type() == ComboEvent.Type.DROPPED && !e.critical()).mapToInt(ComboEvent::seq)
                .reduce(0, (a, b) -> b);
    }

    // The server.

    private void serverTick() {
        hear(toServer);
        world.getOrDefault((int) now, List.of()).forEach(Runnable::run);
        serverAirTicks = serverAloft ? serverAirTicks + 1 : 0;
        if (!serverAloft) serverFeet.landed();
        serverFeet.keepPlace(now, server);
        server.choose(StrikeChoice.choose(serverFacts(), offset));
        for (ComboEvent e : server.tick(now, flags(serverFeet), T, true)) {
            switch (e.type()) {
                case STARTED -> {
                    if (e.critical() && !pays()) {
                        server.cancelSeq(e.seq());
                        break;
                    }
                    played.add(e.move() + " " + e.hit() + " at " + (now - up));
                    serverFeet.struck(e.move());
                }
                case IMPACT -> {
                    if (!e.critical()) { streak.connect(now, CRITICAL); showStreak(); }
                }
                case CANCELLED, DROPPED -> refuse(e.seq());
                default -> { }
            }
        }
        streak.tick(now, CRITICAL);
    }

    private void pressed(int number, StrikeOrder told) {
        assertNotEquals(Move.CRITICAL, told.move(), "it is never told as a press");
        offset = StrikeChoice.offset(told.move(), serverFacts(), T.serverSlackTicks());
        StrikeOrder order = new StrikeOrder(StrikeChoice.choose(serverFacts(), offset), told.place(), told.timed());
        if (server.press(now, number, order, flags(serverFeet), SWORD, T, true) == PressResult.IGNORED) refuse(number);
    }

    private StrikeChoice.Facts serverFacts() { return serverFeet.facts(SWORD, false, false, now); }

    private void asked(int number, int instead, int foe, long since) {
        openFoe = foe;
        openSince = since;
        if (!earns()) {
            refuse(number);
            return;
        }
        server.awaitCritical(SWORD.spec(Move.CRITICAL, 0), number, instead, granted());
    }

    private boolean granted() {
        Rival rival = rivals.get(openFoe);
        return rival != null && rival.opening.grants(openSince, now) && rival.distance <= REACH + SLACK;
    }

    private boolean earns() { return (granted() || streak.charged(CRITICAL)) && serverStamina >= CRITICAL_COST - LATE; }

    private boolean pays() {
        if (!earns()) return false;
        serverStamina = Math.max(0, serverStamina - CRITICAL_COST);
        if (granted()) close(openFoe);
        streak.lose();
        showStreak();
        return true;
    }

    private void open(int id, int ticks) {
        Rival rival = rivals.get(id);
        long until = now + ticks, at = now;
        rival.opening.open(now, until);
        answer(() -> {
            rival.toldUntil = until + down;
            rival.toldAt = at;
        });
    }

    private void close(int id) {
        Rival rival = rivals.get(id);
        long since = openSince;
        rival.opening.close(since);
        spent.add(id);
        answer(() -> { if (rival.toldAt == since) rival.toldUntil = NEVER; });
    }

    private void showStreak() {
        int hits = streak.hits();
        answer(() -> streakShown = hits);
    }

    private void refuse(int number) {
        answer(() -> {
            refused.add(number);
            asked.refused(number);
            client.cancelSeq(number);
        });
    }

    private Set<ComboFlag> flags(Footwork feet) {
        return feet.holds(CutMatrix.Action.STRIKE, now) ? EnumSet.of(ComboFlag.DASHING) : EnumSet.noneOf(ComboFlag.class);
    }
}
