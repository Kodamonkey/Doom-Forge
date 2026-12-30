package dev.doomforge.combat.core;

import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormChoice;
import dev.doomforge.combat.core.twinblades.FormRules;
import dev.doomforge.combat.core.twinblades.FormRun;
import dev.doomforge.combat.core.twinblades.FormSpec;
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
import java.util.Optional;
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
    private static final GuardTuning GUARD = GuardTuning.defaults().withNewCore();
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
    /** "CHAIN 0": every contact that the player has seen on their own machine. */
    final List<String> touched = new ArrayList<>();
    /** The strikes that ran their course on the client. */
    final List<String> finished = new ArrayList<>();
    /** Contacts that were read with the numbers of another strike. */
    final List<String> mistaken = new ArrayList<>();
    /** Bolts that can still be paid for, and those that left with an edge on the server. */
    int essence = 3, edges;
    /** Blows that were parried, that the raised guard stopped, and that hurt. */
    int parried, stopped, hurt;
    /** Parries that the client heard of and that did not free its hands: they had begun something else meanwhile. */
    int heldAfterParry;
    /** After a blow that was thrown back, when each side lets the next one come, by the clock of the client. */
    long clientFree = NEVER, serverFree = NEVER;
    /** Criticals and storms that were refused because a blow had taken the streak and the client did not know. */
    int lostStreak;

    private final int up, down;
    /** Ticks more that what is sent in each tick takes, or null. */
    private Random unsteady;
    private int most;
    private long lastUp = NEVER, lastDown = NEVER;
    private boolean bolt;
    private int turnedFrom = Integer.MAX_VALUE, turnedFor;
    private boolean keepsStreak, silent;
    private final PriorityQueue<Message> toServer = queue(), toClient = queue();
    private final Map<Integer, List<Runnable>> keys = new TreeMap<>(), world = new TreeMap<>();
    private final ComboState client = new ComboState(), server = new ComboState();
    private final FormRun clientForm = new FormRun(), serverForm = new FormRun();
    private final Footwork clientFeet = new Footwork(), serverFeet = new Footwork();
    private final AskedOpenings asked = new AskedOpenings();
    private final SpentStreak spentStreak = new SpentStreak();
    private final StreakState streak = new StreakState();
    private final UnheardParries unheard = new UnheardParries();
    private final StrikesBegun strikesBegun = new StrikesBegun();
    private final ToldPresses told = new ToldPresses();
    private int streakShown, sent, seq, openFoe, airTicks, serverAirTicks;
    private long now, lastEnd = -100, openSince;
    private boolean clicked, down_, held, aloft, serverAloft;
    /** The weapon in the hand; and with the daggers, the forms that the player knows. */
    private MoveTable table = SWORD;
    private Set<Form> known = Set.of();
    private boolean guards;
    private final GuardState serverGuard = new GuardState();
    private long keptAt = NEVER, defendedAt = NEVER, serverDefendedAt = NEVER;
    private int serverAimed = 1;
    /** The guards, dashes and spells that wait for the form in progress to let them out. */
    private final List<Runnable> waiting = new ArrayList<>();
    private FormAsked formAsked;

    private record FormAsked(Form form, int number, boolean covered, long at) {}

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
    /** The daggers, in the hands of somebody who knows these forms. */
    TwoSides daggers(Form... forms) {
        WeaponProfile light = WeaponProfile.defaults(WeaponKind.LIGHT);
        table = MoveTable.of(WeaponKind.LIGHT, light.apply(T), light.apply(CRITICAL.hit()));
        known = Set.of(forms);
        return this;
    }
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
        return key(t, () -> waiting.add(() -> {
            aboutToCut();
            cutForm(clientForm, client);
            clientFeet.moves(MobilityMove.DASH, now, DASH_TICKS, 0, client);
            tell(() -> {
                cutShort();
                serverFeet.moves(MobilityMove.DASH, now, DASH_TICKS, 2, server);
            });
        }));
    }
    TwoSides guard(int t) { return key(t, () -> waiting.add(this::raise)); }
    /** The guard goes up in the first tick and comes down in the last one. */
    TwoSides guards(int from, int to) {
        return guard(from).key(from, () -> guards = true).key(to, () -> {
            guards = false;
            tell(() -> serverGuard.hold(false));
        });
    }
    /** As {@code ClientCombat.aboutToCut}: the server hears of the contact before it hears of what cuts the strike. */
    private void aboutToCut() {
        int number = client.activeSeq();
        if (client.lands(now)) tell(() -> server.landedAlready(number, now, T.serverSlackTicks(), flags(serverFeet)));
    }
    private void raise() {
        aboutToCut();
        cutForm(clientForm, client);
        client.cutByGuard(now);
        boolean stays = guards;
        tell(() -> {
            cutShort();
            server.cutByGuard(now);
            serverGuard.pressPerfect(now, GUARD, true);
            serverGuard.hold(stays);
        });
    }
    /**
     * A blow of that one lands on the server, by the clock of the client. As {@code DefenseListener}: only the server
     * judges it, by when it heard of the guard, and the player hears of it later. Parried, it opens whoever gave it; if
     * not it is stopped, or it hurts and the streak is gone.
     */
    TwoSides parries(int t, int id, int ticks) {
        world.computeIfAbsent(t + up, k -> new ArrayList<>()).add(() -> {
            if (serverForm.untouchable(now)) return;
            updateGuard();
            Parry how = serverGuard.judge(now, 0, GUARD);
            if (how != Parry.NONE) {
                parry(id, ticks, how);
            } else if (serverGuard.up(now, GUARD)) {
                stopped++;
            } else {
                hurt++;
                if (keepsStreak) return;
                streak.lose();
                showStreak();
            }
        });
        return this;
    }
    /** Being hurt takes no streak away: nothing happens that only the server knows but the parries. */
    TwoSides keepsStreak() {
        keepsStreak = true;
        return this;
    }
    /** As {@code ServerGuard.parry} and {@code ClientGuard.onOutcome}. */
    private void parry(int id, int ticks, Parry how) {
        parried++;
        serverGuard.markParried(how);
        UnheardParries.One one = unheard.add(now, id, Math.max(server.activeSeq(), serverForm.seq()), begun(), server);
        float stamina = DefenseAward.of(how).stamina();
        serverStamina += stamina;
        streak.charge(now, CRITICAL);
        showStreak();
        answer(() -> {
            clientStamina += stamina;
            UnheardParries.frees(now, one.started(), strikesBegun.last(), client);
            if (client.owes(now)) heldAfterParry++;
            defendedAt = now;
            if (!silent) tell(() -> heard(one.number()));
        });
        open(id, ticks);
    }
    private void heard(int parry) {
        unheard.heard(parry, now, begun(), server).ifPresent(p -> serverDefendedAt = p.at());
    }

    /** A client that is not ours does not say that it has heard of a parry, or says it when it likes. */
    TwoSides silent() {
        silent = true;
        return this;
    }
    TwoSides claimsHeard(int t, int parry) { return key(t, () -> tell(() -> heard(parry))); }

    private int begun() { return server.begun() + serverForm.begun(); }

    private void updateGuard() {
        serverGuard.opensKept(now, GUARD, true);
        serverGuard.update(now, flags(serverFeet), server.active() || serverForm.active(), GUARD);
    }
    /** The key of a bolt goes up: with a hit on its way, it leaves with its edge. */
    TwoSides bolt(int t) { return key(t, () -> { if (client.active() && !client.landed()) bolt = true; else cast(); }); }
    TwoSides spell(int t) { return key(t, this::cast); }
    private void cast() {
        if (clientForm.crosses(now)) {
            waiting.add(this::cast);
            return;
        }
        aboutToCut();
        cutForm(clientForm, client);
        client.cutBySpell(now, table.spellGrace());
        tell(this::spelled);
    }
    private void spelled() {
        if (serverForm.crosses(now)) cutShort(); else stopForm();
        server.cutBySpell(now, table.spellGrace());
    }
    /** A client that is not ours says that its bolt leaves now with an edge. */
    TwoSides claimsEdge(int t) { return key(t, () -> tell(this::edge)); }
    /** The same, that the strike of that press has landed on its side. */
    TwoSides claimsLanded(int t, int number) {
        return key(t, () -> tell(() -> server.landedAlready(number, now, T.serverSlackTicks(), flags(serverFeet))));
    }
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
    TwoSides claimsPress(int t, int number) { return key(t, () -> tell(() -> pressed(number, new StrikeOrder(Move.CHAIN, 0, false), ComboState.NO_PRESS))); }
    TwoSides claimsForm(int t, int number, Form form) { return key(t, () -> tell(() -> formAsked(form, number))); }
    TwoSides claimsDash(int t) {
        return key(t, () -> tell(() -> {
            cutShort();
            serverFeet.moves(MobilityMove.DASH, now, DASH_TICKS, 2, server);
        }));
    }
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
        if (!clientForm.active() || clientForm.canCut(now)) {
            List<Runnable> jobs = List.copyOf(waiting);
            waiting.clear();
            jobs.forEach(Runnable::run);
        }
        if (bolt && !client.active()) { // Something cut that strike, and its edge will not come.
            bolt = false;
            cast();
        }
        airTicks = aloft ? airTicks + 1 : 0;
        if (!aloft) clientFeet.landed();
        boolean flies = aloft;
        int looks = aimed;
        tell(() -> {
            serverAloft = flies;
            serverAimed = looks;
        });
        clientFeet.keepPlace(now, client);
        Set<ComboFlag> flags = flags(clientFeet);
        clientForm.tick(now);
        clicked = offerForm(clicked, flags);
        Rival rival = rivals.get(aimed);
        boolean open = now < rival.toldUntil + SEEN_LONGER && rival.distance <= REACH && !asked.has(aimed, rival.toldAt);
        Click click = Click.of(clientFeet.facts(table, open, clientStamina >= CRITICAL_COST, now));
        boolean asks = click.critical() && (clicked || client.buffered());
        if (!clicked) {
            client.choose(click.strike().move());
        } else if (click.press(client, now, ++seq, flags, table, T)) {
            StrikeOrder order = client.order();
            int number = seq, after = client.follows();
            tell(() -> pressed(number, order, after));
        }
        clicked = false;
        if (!down_) held = false; else if (client.active()) held = client.move() != Move.CRITICAL;
        boolean full = full();
        boolean wanted = held && (client.active() || now - lastEnd <= 5) && full
                && clientStamina >= CRITICAL_COST;
        client.awaitCritical(asks || wanted ? table.spec(Move.CRITICAL, 0) : null, seq + 1, asks);
        List<ComboEvent> events = client.tick(now, flags, T, false);
        for (ComboEvent e : events) {
            switch (e.type()) {
                case STARTED -> {
                    shown.add(e.move() + " " + e.hit() + " at " + now);
                    strikesBegun.begins(e.seq());
                    clientFeet.struck(e.move(), now);
                    if (e.critical()) {
                        clientStamina -= CRITICAL_COST;
                        seq = e.seq();
                        int number = seq, instead = instead(events), foe = open ? aimed : NOBODY;
                        long since = rival.toldAt;
                        spentStreak.spend(now, number);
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
                    touched.add(e.move() + " " + e.hit());
                    if (bolt) tell(this::edge);
                    bolt = false;
                }
                default -> { }
            }
        }
    }

    /** As {@code ClientForms.press}: the forms have the click before the combo. True if it is left for the combo. */
    private boolean offerForm(boolean pressed, Set<ComboFlag> flags) {
        if (clientForm.active()) {
            if (pressed) keptAt = now;
            return false;
        }
        if (!pressed && now - keptAt > 6) return false;
        FormChoice.Facts facts = formFacts(guards && !client.active() && !client.buffered(), full(), clientStamina, defendedAt, aimed);
        Optional<Form> form = FormChoice.choose(facts);
        if (form.isEmpty()) {
            keptAt = NEVER;
            return true;
        }
        if (client.owes(now) || flags.contains(ComboFlag.DASHING)) {
            if (pressed) keptAt = now;
            return false;
        }
        keptAt = NEVER;
        if (FormChoice.pays(form.get(), facts)) begin(form.get());
        return false;
    }

    private boolean full() { return spentStreak.full(streakShown, CRITICAL.streakHits(), now); }

    private void begin(Form form) {
        int number = ++seq;
        held = false;
        clientStamina -= FormSpec.of(form).stamina();
        if (form == Form.COUNTER_EDGE) defendedAt = NEVER;
        if (FormSpec.of(form).spendsStreak()) spentStreak.spend(now, number);
        clientForm.start(now, form, number);
        strikesBegun.begins(number);
        shown.add(form + " at " + now);
        tell(() -> formAsked(form, number));
    }

    private FormChoice.Facts formFacts(boolean covered, boolean full, float stamina, long defended, int ahead) {
        FormChoice.Facts f = new FormChoice.Facts();
        f.light = !known.isEmpty();
        f.covered = covered;
        f.known = known;
        f.streakFull = full;
        f.foeAt = rivals.get(ahead).distance;
        f.sinceDefence = (int) Math.min(now - defended, 1000);
        f.defendedAt = rivals.get(1).distance;
        f.stamina = stamina;
        return f;
    }

    private void cutForm(FormRun form, ComboState combo) {
        if (!form.active()) return;
        int debt = Math.min(form.left(now), 10);
        form.stop();
        combo.interrupt(now, debt);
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
        if (serverForm.owes()) {
            List<FormRun.Step> blow = serverForm.owed(now);
            landForm(blow);
            if (!blow.isEmpty()) serverForm.stop();
        }
        if (serverForm.active()) landForm(serverForm.tick(now));
        if (formAsked != null) answerForm();
        serverFeet.keepPlace(now, server);
        server.choose(StrikeChoice.choose(serverFacts(), told.offset(server.waitingSeq())));
        for (ComboEvent e : server.tick(now, flags(serverFeet), T, true)) {
            switch (e.type()) {
                case STARTED -> {
                    if (e.critical() && !pays()) {
                        server.cancelSeq(e.seq());
                        giveBack();
                        break;
                    }
                    played.add(e.move() + " " + e.hit() + " at " + (now - up));
                    serverFeet.struck(e.move(), now);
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
        updateGuard();
    }

    private void turnBack() {
        int number = server.active() ? server.activeSeq() : serverForm.lands() ? serverForm.seq() : ComboState.NO_PRESS, ticks = turnedFor;
        turnedFrom = Integer.MAX_VALUE;
        int debt = Math.min(serverForm.left(now), 10);
        serverForm.stop();
        server.interrupt(now, ticks + debt);
        serverFree = freeFrom(server) - up;
        answer(() -> {
            clientForm.stop();
            if (clientForm.knows(number)) {
                client.interruptAfter(Math.min(clientForm.endOf(number), now + 10), ticks);
            } else {
                client.interrupt(now, ticks, number);
            }
            clientFree = freeFrom(client);
        });
    }

    private long freeFrom(ComboState combo) {
        long at = now;
        while (combo.owes(at)) at++;
        return at;
    }

    private void edge() {
        boolean edge = server.nearContact(now, T.serverSlackTicks());
        if (essence == 0) return;
        essence--;
        if (edge && server.touched(now, T.serverSlackTicks())) edges++; else spelled();
    }

    /** As {@code ServerForms}. */
    private void formAsked(Form form, int number) {
        formAsked = new FormAsked(form, number, serverGuard.held(), now);
        answerForm();
    }

    private void answerForm() {
        FormAsked asks = formAsked;
        if (serverForm.nearlyOver(now, 0)) formOver();
        boolean waits = FormRules.waits(serverForm, server, flags(serverFeet), now);
        if (waits && now - asks.at < T.serverSlackTicks() + 1) return;
        formAsked = null;
        FormSpec spec = FormSpec.of(asks.form);
        FormChoice.Facts facts = formFacts(asks.covered, streak.charged(CRITICAL), serverStamina + LATE, serverDefendedAt, serverAimed);
        if (waits || !FormChoice.allows(asks.form, facts, T.serverSlackTicks() + Math.min(up + down, 12), 0.5)) {
            if (!waits && asks.form == Form.EDGE_STORM && !facts.streakFull) lostStreak++;
            refuse(asks.number);
            answer(() -> clientStamina += spec.stamina());
            return;
        }
        serverStamina = Math.max(0, serverStamina - spec.stamina());
        if (spec.crossing() > 0) serverForm.startBehind(now, asks.form, asks.number); else serverForm.start(now, asks.form, asks.number);
        if (asks.form == Form.COUNTER_EDGE) serverDefendedAt = NEVER;
        if (spec.spendsStreak()) {
            streak.lose();
            showStreak();
        }
        played.add(asks.form + " at " + (now - up));
    }

    private void landForm(List<FormRun.Step> steps) {
        for (FormRun.Step step : steps) {
            if (step.ended()) continue;
            landed.add(serverForm.form() + " " + step.contact() + " at " + (now - up));
            if (step.contact() == 0 && !FormSpec.of(serverForm.form()).spendsStreak()) {
                streak.connect(now, CRITICAL);
                showStreak();
            }
            if (now - up >= turnedFrom && serverForm.bounces()) {
                turnBack();
                return;
            }
        }
    }

    /** They have cut it on their own side already. */
    private void cutShort() {
        if (formAsked != null) {
            float cost = FormSpec.of(formAsked.form).stamina();
            refuse(formAsked.number);
            formAsked = null;
            answer(() -> clientStamina += cost);
        }
        if (!serverForm.active()) return;
        int debt = Math.min(serverForm.left(now), 10);
        landForm(serverForm.cutShort(now, 1, T.serverSlackTicks()));
        if (!serverForm.owes()) serverForm.stop();
        server.interrupt(now, debt);
    }

    private void stopForm() {
        if (!serverForm.active()) return;
        int number = serverForm.seq();
        cutForm(serverForm, server);
        refuse(number);
    }

    private boolean formOver() {
        if (!serverForm.nearlyOver(now, T.serverSlackTicks() + 1)) return false;
        landForm(serverForm.cutShort(now, 1, T.serverSlackTicks()));
        if (!serverForm.owes()) serverForm.stop();
        return true;
    }

    private void pressed(int number, StrikeOrder said, int after) {
        assertNotEquals(Move.CRITICAL, said.move(), "it is never told as a press");
        int offset = StrikeChoice.offset(said.move(), serverFacts(), T.serverSlackTicks());
        StrikeOrder order = new StrikeOrder(StrikeChoice.choose(serverFacts(), offset), said.place(), said.timed());
        if (!formOver() || server.press(now, number, order, after, flags(serverFeet), table, T, true) == PressResult.IGNORED) refuse(number);
        else told.add(number, said, now, offset, 0);
    }

    private StrikeChoice.Facts serverFacts() { return serverFeet.facts(table, false, false, now); }

    private void asked(int number, int instead, int foe, long since) {
        if (!serverForm.nearlyOver(now, T.serverSlackTicks() + 1) || server.owes(now + T.serverSlackTicks()) || !earns(foe, since)) {
            if (!granted(foe, since) && !streak.charged(CRITICAL)) lostStreak++;
            server.withdraw(instead);
            refuse(number);
            giveBack();
            return;
        }
        formOver();
        openFoe = granted(foe, since) ? foe : NOBODY;
        openSince = since;
        server.awaitCritical(table.spec(Move.CRITICAL, 0), number, instead, granted(foe, since));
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
            spentStreak.refused(number);
            strikesBegun.refused(number);
            client.cancelSeq(number);
            if (clientForm.active() && clientForm.seq() == number) cutForm(clientForm, client);
        });
    }

    private Set<ComboFlag> flags(Footwork feet) {
        return feet.holds(CutMatrix.Action.STRIKE, now) ? EnumSet.of(ComboFlag.DASHING) : EnumSet.noneOf(ComboFlag.class);
    }
}
