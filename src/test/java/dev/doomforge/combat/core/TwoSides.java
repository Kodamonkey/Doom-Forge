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
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * One player with a sword, played on their own machine and on the server at the same time, with some ticks of delay
 * between both. Each side runs the rules of the game on its own state and only hears of the other by messages. What
 * comes out is what each one played: with a steady delay it has to be the same, and with an {@link #uneven} one almost.
 */
final class TwoSides {
    static final int DASH_TICKS = 6;
    static final float CRITICAL_COST = 4, LATE = 0.3f;
    static final double REACH = 4.5, SLACK = 2;
    /** Ticks more that a body still looks staggered to the client. */
    private static final int SEEN_LONGER = 2;
    static final int NOBODY = -1;
    private static final long NEVER = -1000;
    private static final ComboTuning T = ComboTuning.defaults();
    private static final CriticalTuning CRITICAL = CriticalTuning.defaults();
    private static final MoveTable SWORD = MoveTable.SWORD;

    /** One that can be opened. {@code told} is what the client knows of it. */
    static final class Rival {
        double distance;
        final Opening opening = new Opening();
        long toldUntil = NEVER, toldAt = NEVER, openedAt = NEVER;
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
    /** "CHAIN 0 at 3": every contact that the server has read, by the clock of the client. */
    final List<String> landed = new ArrayList<>();
    /** The strikes that ran their course on the client. */
    final List<String> finished = new ArrayList<>();
    /** Contacts that were read with the numbers of another strike. */
    final List<String> mistaken = new ArrayList<>();
    /** Bolts that can still be paid for, and those that left with an edge on the server. */
    int essence = 3, edges;

    private final int up, down;
    /** Ticks more that what is sent in each tick takes, or null. */
    private Random unsteady;
    private int most;
    private long lastUp = NEVER, lastDown = NEVER;
    private boolean bolt;
    private int turnedFrom = Integer.MAX_VALUE, turnedFor;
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

    /** Each tick takes up to this many ticks more to arrive, never before the one that was sent earlier. */
    TwoSides uneven(long seed, int most) {
        unsteady = new Random(seed);
        this.most = most;
        return this;
    }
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
    /** The key of a bolt goes up: with a hit on its way, it leaves with its edge. */
    TwoSides bolt(int t) { return key(t, () -> { if (client.active() && !client.landed()) bolt = true; else cast(); }); }
    TwoSides spell(int t) { return key(t, this::cast); }
    private void cast() {
        client.cutBySpell(now, SWORD.spellGrace());
        tell(() -> server.cutBySpell(now, SWORD.spellGrace()));
    }
    /** A client that is not ours says that its bolt leaves now with an edge. */
    TwoSides claimsEdge(int t) { return key(t, () -> tell(this::edge)); }
    /** The same, for a critical on somebody that it knows to be open. */
    TwoSides claimsCritical(int t, int number, int foe) { return claimsCritical(t, number, 0, foe); }
    /** The same, which says that it takes the place of a press. */
    TwoSides claimsCritical(int t, int number, int instead, int foe) {
        return key(t, () -> {
            long since = foe == NOBODY ? 0 : rivals.get(foe).toldAt;
            tell(() -> asked(number, instead, foe, since));
        });
    }
    /** They walk, or say that they do: from now on that one is this far for the server. */
    TwoSides steps(int t, int foe, double distance) { return key(t, () -> tell(() -> rivals.get(foe).distance = distance)); }
    TwoSides claimsPress(int t, int number) { return key(t, () -> tell(() -> pressed(number, new StrikeOrder(Move.CHAIN, 0, false)))); }
    TwoSides claimsGuard(int t) { return key(t, () -> tell(() -> server.cutByGuard(now))); }
    /** The first contact from this tick on is thrown back by a guard. */
    TwoSides turnsBack(int from, int ticks) {
        turnedFrom = from;
        turnedFor = ticks;
        return this;
    }
    /** Somebody else has their critical on that one. */
    TwoSides taken(int t, int id) {
        world.computeIfAbsent(t, k -> new ArrayList<>()).add(() -> shut(id, rivals.get(id).openedAt));
        return this;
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

    private void tell(Runnable job) { toServer.add(new Message(lastUp, sent++, job)); }

    private void answer(Runnable job) { toClient.add(new Message(lastDown, sent++, job)); }

    /** What is sent in one tick arrives together. */
    private int late() { return unsteady == null ? 0 : unsteady.nextInt(most + 1); }

    // Time.

    TwoSides play(int last) {
        for (long t = -40; t <= last + up + most; t++) {
            now = t;
            lastUp = Math.max(lastUp, now + up + late());
            lastDown = Math.max(lastDown, now + down + late());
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
        if (bolt && !client.active()) { // Something cut that strike, and its edge will not come.
            bolt = false;
            cast();
        }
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
                case ENDED -> {
                    lastEnd = now;
                    finished.add(e.move() + " " + e.hit());
                }
                case IMPACT -> {
                    if (bolt) tell(this::edge);
                    bolt = false;
                }
                default -> { }
            }
        }
    }

    private static int instead(List<ComboEvent> events) {
        return events.stream().filter(e -> e.type() == ComboEvent.Type.DROPPED && e.move() != Move.CRITICAL).mapToInt(ComboEvent::seq)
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
                        giveBack();
                        break;
                    }
                    played.add(e.move() + " " + e.hit() + " at " + (now - up));
                    serverFeet.struck(e.move());
                }
                case IMPACT -> {
                    landed.add(e.move() + " " + e.hit() + " at " + (now - up));
                    if (server.activeSeq() != e.seq()) mistaken.add(landed.getLast());
                    if (now - up >= turnedFrom) {
                        turnBack();
                        break;
                    }
                    if (!e.critical()) { streak.connect(now, CRITICAL); showStreak(); }
                }
                case CANCELLED, DROPPED -> {
                    refuse(e.seq());
                    if (e.move() == Move.CRITICAL && e.type() == ComboEvent.Type.DROPPED) giveBack();
                }
                default -> { }
            }
        }
        streak.tick(now, CRITICAL);
    }

    private void turnBack() {
        int number = server.active() ? server.activeSeq() : ComboState.NO_PRESS, ticks = turnedFor;
        turnedFrom = Integer.MAX_VALUE;
        server.interrupt(now, ticks);
        answer(() -> client.interrupt(now, ticks, number));
    }

    private void edge() {
        boolean edge = server.nearContact(now, T.serverSlackTicks());
        if (essence == 0) return;
        essence--;
        if (edge && server.touched(now, T.serverSlackTicks())) edges++; else server.cutBySpell(now, SWORD.spellGrace());
    }

    private void pressed(int number, StrikeOrder told) {
        assertNotEquals(Move.CRITICAL, told.move(), "it is never told as a press");
        offset = StrikeChoice.offset(told.move(), serverFacts(), T.serverSlackTicks());
        StrikeOrder order = new StrikeOrder(StrikeChoice.choose(serverFacts(), offset), told.place(), told.timed());
        if (server.press(now, number, order, flags(serverFeet), SWORD, T, true) == PressResult.IGNORED) refuse(number);
    }

    private StrikeChoice.Facts serverFacts() { return serverFeet.facts(SWORD, false, false, now); }

    private void asked(int number, int instead, int foe, long since) {
        if (server.owes(now + T.serverSlackTicks()) || !earns(foe, since)) {
            server.withdraw(instead);
            refuse(number);
            giveBack();
            return;
        }
        openFoe = granted(foe, since) ? foe : NOBODY;
        openSince = since;
        server.awaitCritical(SWORD.spec(Move.CRITICAL, 0), number, instead, granted(foe, since));
    }

    private boolean granted(int foe, long since) {
        Rival rival = rivals.get(foe);
        return rival != null && rival.opening.grants(since, now) && rival.distance <= REACH + SLACK;
    }

    private boolean earns(int foe, long since) { return (granted(foe, since) || streak.charged(CRITICAL)) && serverStamina >= CRITICAL_COST - LATE; }

    private boolean pays() {
        boolean open = openFoe != NOBODY && rivals.get(openFoe).opening.grants(openSince, now);
        if (!open && !streak.charged(CRITICAL) || serverStamina < CRITICAL_COST - LATE) return false;
        serverStamina = Math.max(0, serverStamina - CRITICAL_COST);
        if (open) close(openFoe);
        streak.lose();
        showStreak();
        return true;
    }

    private void open(int id, int ticks) {
        Rival rival = rivals.get(id);
        long until = now + ticks, at = now;
        rival.opening.open(now, until);
        rival.openedAt = now;
        answer(() -> {
            rival.toldUntil = until + down;
            rival.toldAt = at;
        });
    }

    private void close(int id) {
        shut(id, openSince);
        spent.add(id);
    }

    private void shut(int id, long since) {
        Rival rival = rivals.get(id);
        rival.opening.close(since);
        answer(() -> { if (rival.toldAt == since) rival.toldUntil = NEVER; });
    }

    private void showStreak() {
        int hits = streak.hits();
        answer(() -> streakShown = hits);
    }

    /** The client already took the cost off its own bar. */
    private void giveBack() { answer(() -> clientStamina += CRITICAL_COST); }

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
