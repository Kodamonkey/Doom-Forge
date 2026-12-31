package dev.doomforge.combat.core;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The combo state machine. Not thread-safe; one instance per player and per side.
 *
 * <p>A press that brings a {@link MoveTable} plays by the rules of the new core: a hit asked for on the beat comes
 * on the link, a cut hit leaves a debt and keeps its place in the combo, and some strikes cut for several ticks.
 * Without a table everything is as it was before them.
 */
public final class ComboState {
    /** Stands for the critical wherever a hit of the combo is named by its number. What follows it is the first hit. */
    public static final int CRITICAL = -1;
    /** Stands for no press at all where one is named by its number. */
    public static final int NO_PRESS = 0;
    /** Flags that refuse a press outright; {@link ComboFlag#DASHING} only delays it. */
    private static final Set<ComboFlag> BLOCKING = EnumSet.of(ComboFlag.NO_WEAPON, ComboFlag.BAD_STATE,
            ComboFlag.USING_ITEM, ComboFlag.HOLDING_SPELL, ComboFlag.LOCKED);
    /** With the new core these only delay it. */
    private static final Set<ComboFlag> BUSY = EnumSet.of(ComboFlag.USING_ITEM, ComboFlag.HOLDING_SPELL);
    /** With the new core, how long a press is kept outside a hit of the player's own. */
    private static final int KEPT_TICKS = 6;
    private static final int THIRD = 2;
    /** What a strike of a movement adds to its damage as the third of the combo. */
    private static final float THIRD_BONUS = 0.30f;
    private static final StrikeOrder GO_ON = StrikeOrder.of(Move.CHAIN);
    private static final StrikeOrder START_OVER = new StrikeOrder(Move.CHAIN, 0, false);

    private final List<ComboEvent> pending = new ArrayList<>();
    private boolean active;
    private boolean impactDone;
    private int hitIndex;
    /** The hit in progress keeps the numbers it started with, whatever is in the hand now. */
    private HitSpec hit;
    private MoveSpec spec;
    private Move move = Move.CHAIN;
    /** It plays by the rules of the new core. */
    private boolean newRules;
    private boolean timed;
    private boolean repeated;
    /** Something stopped it before its end. */
    private boolean cutShort;
    /** The last tick in which it cut. */
    private long cutAt;
    /** By the cut in progress. */
    private final Set<Integer> struck = new HashSet<>();
    private boolean connected;
    /** The strike that made contact before this one. */
    private Move lastMove;
    private long hitStart;
    private int activeSeq;
    /** The hit before that one: the press that started it and when it was over, or would have been. */
    private int previousSeq;
    private long previousEnd;
    private long previousLink;
    private boolean buffered;
    private int bufferedSeq;
    private StrikeOrder bufferedOrder;
    /** Null for a press without the new core. */
    private MoveTable bufferedTable;
    private boolean bufferedTimed;
    /** The server has already said what the kept press is: {@link #correct}. */
    private boolean bufferedTold;
    private long bufferedAt;
    /**
     * On the server: a press behind the one that waits, or null. The player's own side never sends a second one until
     * the first has come out there, so this side is only a moment late, and refusing it would take away a strike.
     */
    private Behind behind;
    private int nextHit;
    /** Hits of the combo being played. */
    private int places = 1;
    private long lastEnd;
    /** End of a hit that was cut short by losing the weapon; until then no other hit starts. */
    private long recoverUntil = Long.MIN_VALUE;
    /** The link of the last hit that was cut: what the feet leave of its debt. */
    private long owedLink = Long.MIN_VALUE;
    /** Ticks after {@link #lastEnd} during which the place in the combo is remembered. */
    private int memory;
    /** A critical waiting for the current hit to end, or null. It goes before a kept press. */
    private MoveSpec critical;
    private boolean criticalNewRules;
    /** It is for somebody open: it does not wait for the end of a hit that has landed. */
    private boolean criticalHurries;
    private int criticalSeq;
    private int stops;
    private int begun;
    private final AirString air = new AirString();
    /** The jump after a lift lets go of it from this tick on. */
    private long leapFrom = Long.MAX_VALUE;
    private int silentContact;

    private record Behind(int seq, StrikeOrder order, MoveTable table) {}

    public ComboState() {}

    public boolean active() { return active; }

    /** The numbers of the hit in progress, or of the last one that started; null before the first. */
    public HitSpec hit() { return hit; }

    /** All its numbers. */
    public MoveSpec spec() { return spec; }

    /** The hit in progress, or the last one that started; from 0, or {@link #CRITICAL}. */
    public int hitIndex() { return hitIndex; }

    /** Game time at which the current (or last) hit started. */
    public long hitStart() { return hitStart; }

    /** The press that started the current (or last) hit. */
    public int activeSeq() { return activeSeq; }

    /** What kind of strike it is, or was. */
    public Move move() { return move; }

    /** The hit in progress has made contact. */
    public boolean landed() { return active && impactDone; }

    /** The hit in progress has made contact and cuts again after this tick. */
    public boolean cutsOn(long now) { return landed() && now - hitStart + 1 < spec.windup() + spec.active(); }

    /** The hit in progress makes contact now, or some ticks before or after. */
    public boolean nearContact(long now, int ticks) { return active && Math.abs(now - hitStart - hit.impactTick()) <= ticks; }

    /**
     * On the server: the player says that their blade has touched, for a bolt leaves with it. If the contact is about to
     * come here too it comes now, so that whatever they do next does not take it away.
     *
     * @return false if it is too far from the contact to be true
     */
    public boolean touched(long now, int slack) {
        if (!nearContact(now, slack)) return false;
        if (!impactDone) impact(now);
        return true;
    }

    /** On the player's own side: whatever cuts the hit in progress now leaves its contact done, and the server has to know. */
    public boolean lands(long now) { return active && (impactDone || newRules && now - hitStart >= hit.impactTick()); }

    /**
     * On the server: the player's own side has seen the hit of that press land, and is about to cut it. The same as
     * {@link #touched}, for a hit that is named. Not for whoever has lost their weapon or cannot fight any more, which
     * the player may not know.
     */
    public boolean landedAlready(int seq, long now, int slack, Set<ComboFlag> flags) {
        return activeSeq == seq && !flags.contains(ComboFlag.NO_WEAPON) && !flags.contains(ComboFlag.BAD_STATE) && touched(now, slack);
    }

    /** Before a press or a tick from which a silent strike may come: the tick of its contact, if whoever it is for is far. */
    public void reachesIn(int ticks) { silentContact = ticks; }

    /** The strikes of this flight. */
    public AirString air() { return air; }

    /** The player is on the ground. */
    public void grounded() { air.landed(); }

    /**
     * With the new core, the player jumps. After the contact of a lift that is what goes on with it: the next strike may
     * come from the following tick on.
     */
    public void jumped(long now) {
        if (landed() && move == Move.LAUNCH) leapFrom = now + 1;
    }

    /**
     * With the new core, the jump key came right after the click: the strike in progress is a lift, begun when it did.
     *
     * @return false if it cannot be: it has landed, or this weapon has none
     */
    public boolean launch(MoveTable table) {
        if (!active || !newRules || impactDone || !table.moves().contains(Move.LAUNCH)) return false;
        int place = Math.max(0, hitIndex);
        become(Move.LAUNCH, place, numbers(Move.LAUNCH, place, table));
        return true;
    }

    /** It came out on the beat of the one before. */
    public boolean timed() { return timed; }

    /** It is the same strike of a movement as the one before. */
    public boolean repeated() { return repeated; }

    /** The blade reaches this one, by id. True the first time in each of its cuts: none hurts anybody twice. */
    public boolean strikes(int id) {
        connected = true;
        return struck.add(id);
    }

    /** The current (or last) hit has reached somebody. */
    public boolean connected() { return connected; }

    /** The same, of its last cut. */
    public boolean cutConnected() { return !struck.isEmpty(); }

    /** The recovery of something that was cut is not over: no strike may start yet. */
    public boolean owes(long now) { return now < recoverUntil; }

    /** True if a press is waiting for its turn. */
    public boolean buffered() { return buffered; }

    /** The press that is waiting for its turn, or {@link #NO_PRESS}. */
    public int waitingSeq() { return buffered ? bufferedSeq : NO_PRESS; }

    /** A press or a critical is waiting for its turn. */
    public boolean asked() { return buffered || critical != null; }

    /**
     * After an accepted press: true if it leads to the first hit of the combo. The client sends this
     * with the press, because the server's longer chain window could otherwise continue a combo that
     * the client started over.
     */
    public boolean startsOver() {
        if (!active) return nextHit == 0;
        return !buffered && hitIndex == 0;
    }

    /** A press whose place in the combo is decided here, by the chain window. */
    public PressResult press(long now, int seq, Set<ComboFlag> flags, ComboTuning t, boolean server) {
        return press(now, seq, false, flags, t, server);
    }

    /**
     * An attack press. During a hit or a dash it is kept, one at most, or one more on the server; it never shortens the hit.
     *
     * @param startOver true to go to the first hit even if the chain window is still open
     */
    public PressResult press(long now, int seq, boolean startOver, Set<ComboFlag> flags, ComboTuning t,
            boolean server) {
        return press(now, seq, startOver ? START_OVER : GO_ON, flags, null, t, server);
    }

    /**
     * An attack press with the new core. During a hit the first one is kept, and on its beat it brings the next hit
     * forward; outside a hit the last one is kept, for a moment.
     */
    public PressResult press(long now, int seq, StrikeOrder order, Set<ComboFlag> flags, MoveTable table,
            ComboTuning t, boolean server) {
        return press(now, seq, order, NO_PRESS, flags, table, t, server);
    }

    /** @param after on the server, with the new core, what the client said of {@link #follows} */
    public PressResult press(long now, int seq, StrikeOrder order, int after, Set<ComboFlag> flags, MoveTable table,
            ComboTuning t, boolean server) {
        if (blocked(flags, table, t)) return PressResult.IGNORED;
        boolean onBeat = order.timed() && newRules && !cutShort
                && spec.onBeat(now - hitStart, server ? t.serverSlackTicks() : 0);
        if (!active && !waits(now, flags, table != null)) {
            if (buffered && (table == null || server && after == bufferedSeq)) { // Due on this very tick, and it was asked for first.
                startKept(now, t, server);
                keep(now, seq, order, table, false);
                return PressResult.BUFFERED;
            }
            dropKept(); // Kept until this very tick: the last one is the one that counts.
            start(now, seq, order, table, onBeat, t, server);
            return PressResult.STARTED;
        }
        if (buffered) {
            if (server && behind == null && (table == null || after == bufferedSeq)) {
                behind = new Behind(seq, order, table);
                return PressResult.BUFFERED;
            }
            if (active || table == null) return PressResult.IGNORED;
            dropKept();
        }
        keep(now, seq, order, table, onBeat);
        return PressResult.BUFFERED;
    }

    private void keep(long now, int seq, StrikeOrder order, MoveTable table, boolean onBeat) {
        buffered = true;
        bufferedSeq = seq;
        bufferedOrder = order;
        bufferedTable = table;
        bufferedTimed = onBeat;
        bufferedTold = false;
        bufferedAt = now;
    }

    /** The kept press comes out, and the one behind it is the one that waits. */
    private void startKept(long now, ComboTuning t, boolean server) {
        start(now, bufferedSeq, bufferedOrder, bufferedTable, bufferedTimed, t, server);
        nextWaits(now);
    }

    /** The kept press is gone, one way or another. */
    private void nextWaits(long now) {
        Behind next = behind;
        behind = null;
        buffered = false;
        if (next != null) keep(now, next.seq, next.order, next.table, false);
    }

    /** With the new core: a strike asked for now would come out at once. */
    public boolean ready(long now, Set<ComboFlag> flags) { return !active && !waits(now, flags, true); }

    /**
     * The press whose hit was in progress when the last one was accepted, or {@link #NO_PRESS}. The client sends this
     * with it: if that hit is still waiting on the server, the new press goes behind it and not in its place.
     */
    public int follows() { return active ? activeSeq : NO_PRESS; }

    /** What became of a press just accepted, with the new core: the client sends this with it. */
    public StrikeOrder order() {
        if (!buffered) return new StrikeOrder(move, Math.max(0, hitIndex), timed);
        int place = active ? placeAfter(true) : bufferedAt - lastEnd <= memory ? nextHit : 0;
        return new StrikeOrder(bufferedOrder.move(), place, bufferedTimed);
    }

    /** What the kept press will be, if the weapon can: with the new core the body decides it until it starts. */
    public void choose(Move other) {
        if (buffered && !bufferedTold && bufferedTable != null && bufferedTable.moves().contains(other)) {
            bufferedOrder = bufferedOrder.as(other);
        }
    }

    /**
     * Asks for a critical as soon as the hit in progress ends, or takes the request back with null. The kept
     * press is given up when it starts. Whether it is deserved and paid for is up to the caller.
     */
    public void requestCritical(HitSpec spec, int seq) {
        critical = spec == null ? null : MoveSpec.of(spec);
        criticalNewRules = false;
        criticalHurries = false;
        criticalSeq = seq;
    }

    /**
     * The same with the new core. It starts when the kept press would, so on the link if that one was on the beat.
     *
     * @param open it is for somebody open, so it cuts the hit in progress once that one has landed
     */
    public void awaitCritical(MoveSpec spec, int seq, boolean open) {
        critical = spec;
        criticalNewRules = true;
        criticalHurries = open;
        criticalSeq = seq;
    }

    /**
     * On the server, with the new core: the player's own side has just started a critical.
     *
     * @param instead the press whose place it takes. One still kept stays until the critical starts, which may be on its beat
     */
    public void awaitCritical(MoveSpec spec, int seq, int instead, boolean open) {
        if (activeSeq == instead && !impactDone) cancelSeq(instead); // One that has landed is not forgiven its recovery.
        awaitCritical(spec, seq, open);
    }

    /**
     * On the server, with the new core: the player's own side gave that press up, and nothing took its place. If it is
     * still kept it is gone; if it came out already it goes no further. One that has landed is not forgiven its recovery.
     * One that has not owes nothing: the player's own side stopped it too, and does not know of any wait.
     */
    public void withdraw(int seq) {
        if (active && activeSeq == seq) {
            if (impactDone) loseWeapon(); else cancelSeq(seq);
        } else if (buffered && bufferedSeq == seq) {
            nextWaits(bufferedAt);
        } else if (behind != null && behind.seq == seq) {
            behind = null;
        }
    }

    /** Advances to {@code now}. Returns, in order, everything that happened since the previous call. */
    public List<ComboEvent> tick(long now, Set<ComboFlag> flags, ComboTuning t, boolean server) {
        // Starting to hold a spell cuts the hit too, but not its recovery: it can be given up for free.
        if (active && (!t.enabled() || flags.contains(ComboFlag.NO_WEAPON) || flags.contains(ComboFlag.BAD_STATE))) {
            loseWeapon();
        } else if (active && flags.contains(ComboFlag.HOLDING_SPELL)) {
            if (newRules) cutByGuard(now); else loseWeapon();
        }
        if (!active && buffered && bufferedTable != null && now - bufferedAt > KEPT_TICKS) {
            emitDropped();
            nextWaits(now);
        }
        if (active) {
            // Before the hit cuts again: nobody would read it.
            boolean over = critical != null && criticalHurries && impactDone && !waits(now, flags, criticalNewRules);
            if (!over) impactIfDue(now);
            if (over || now - hitStart >= hit.durationTicks() || leavesEarly(now)) end(now);
        }
        if (!active && critical != null && !waits(now, flags, criticalNewRules)) {
            dropKept();
            startCritical(now, flags, t);
        }
        if (!active && buffered && !waits(now, flags, bufferedTable != null)) {
            if (!blocked(flags, bufferedTable, t)) {
                startKept(now, t, server);
                impactIfDue(now);
            } else {
                dropKept();
            }
        }
        return news();
    }

    /**
     * What has happened since the last call to this or to {@link #tick}, without going on. After {@link #landedAlready}
     * the blow is dealt with this at once: by the end of the tick there may be another weapon in the hand.
     */
    public List<ComboEvent> news() {
        List<ComboEvent> events = List.copyOf(pending);
        pending.clear();
        return events;
    }

    /**
     * With the new core, the guard goes up: the hit in progress stops, the next one waits for what was left of it,
     * and whatever was asked for before is dropped.
     */
    public void cutByGuard(long now) {
        if (active) {
            long end = hitStart + hit.durationTicks();
            stopShort(now);
            recoverUntil = Math.max(recoverUntil, end);
            lastEnd = recoverUntil;
        }
        dropAsked();
    }

    /**
     * With the new core, a dash or a roll begins: the hit in progress stops, and the next one waits for its link.
     * Moving again does not forgive it. The kept press is still good for a moment.
     */
    public void cutByFeet(long now) {
        if (active) stopShort(now);
        recoverUntil = owedLink;
        bufferedTimed = false;
        dropCritical();
    }

    /**
     * The same for a roll, which only begins once the hit has landed: if it is about to, the roll was heard of too soon.
     *
     * @param early ticks that a roll may be heard of before its time; 0 for the player who rolls
     */
    public void cutByRoll(long now, int early) {
        if (active && !impactDone) impactIfDue(now + early);
        cutByFeet(now);
    }

    /**
     * With the new core, a spell goes out: it stops the hit in progress and forgives every debt.
     *
     * @param grace ticks more than usual that the place in the combo is remembered
     */
    public void cutBySpell(long now, int grace) {
        if (active) stopShort(now);
        dropAsked();
        forgive(now);
        if (lastEnd == now) lastEnd += grace;
    }

    /** With the new core, the player parried a blow: the next hit may start at once. */
    public void parried(long now) { forgive(now); }

    /** With the new core, every tick of a dash, a roll or a jump: the place in the combo is remembered from its end. */
    public void remember(long now) {
        if (!active && now > lastEnd && now - lastEnd <= memory) lastEnd = now;
    }

    private void forgive(long now) {
        recoverUntil = Long.MIN_VALUE;
        owedLink = Long.MIN_VALUE;
        lastEnd = Math.min(lastEnd, now); // The end of a debt may still be to come.
        remember(now);
    }

    /** The contact due on this very tick still happens: feet and guard are read before the blades move. */
    private void stopShort(long now) {
        impactIfDue(now);
        emit(ComboEvent.Type.CANCELLED);
        active = false;
        cutShort = true;
        owedLink = hitStart + spec.link();
        nextHit = placeAfter(impactDone);
        lastEnd = now;
    }

    private void dropAsked() {
        dropKept();
        dropCritical();
    }

    private void dropKept() {
        if (buffered) emitDropped();
        if (behind != null) emit(ComboEvent.Type.DROPPED, hitIndex, behind.seq, behind.order.move());
        buffered = false;
        behind = null;
    }

    private void dropCritical() {
        if (critical != null) emit(ComboEvent.Type.DROPPED, CRITICAL, criticalSeq, Move.CRITICAL);
        critical = null;
    }

    /**
     * Stops the current hit, if any, drops the kept press and sends the combo back to its first hit.
     * The next hit may start at once: this is how a dash or a spell cuts the recovery.
     */
    public void cancel() {
        if (active) emit(ComboEvent.Type.CANCELLED);
        active = false;
        cutShort = true;
        dropAsked();
        nextHit = 0;
        recoverUntil = Long.MIN_VALUE;
        owedLink = Long.MIN_VALUE;
    }

    /**
     * Someone stopped the hit in progress: it ends now, the next one is the first of the combo and has to wait
     * for what was left of this one and {@code extraTicks} more. What was already asked for is dropped. The hit
     * itself gives no event: the caller knows, and shows it.
     */
    public void interrupt(long now, int extraTicks) {
        if (active) {
            stopAt(hitStart + hit.durationTicks(), hitStart + spec.link(), extraTicks);
        } else {
            stopAt(now, now, extraTicks);
        }
    }

    /**
     * The same, told late, about the hit that the press {@code seq} started. Whatever has started meanwhile is cut
     * too, but the wait counts from the end of the hit that was stopped, as it does for whoever stopped it.
     */
    public void interrupt(long now, int extraTicks, int seq) {
        if (seq != NO_PRESS && seq == activeSeq) {
            stopAt(hitStart + hit.durationTicks(), hitStart + spec.link(), extraTicks);
        } else if (seq != NO_PRESS && seq == previousSeq) {
            stopAt(previousEnd, previousLink, extraTicks);
        } else {
            interrupt(now, extraTicks);
        }
    }

    /** The same about a form, which is over by {@code end}: whatever has started since is cut too. */
    public void interruptAfter(long end, int extraTicks) { stopAt(end, end, extraTicks); }

    /** How many times something else than the player has made the hands wait: {@link #interrupt}. */
    int stops() { return stops; }

    /** How many strikes have begun on this side. Unlike the numbers of the presses, nobody else chooses it. */
    public int begun() { return begun; }

    private void stopAt(long end, long link, int extraTicks) {
        stops++;
        long until = recoverUntil;
        active = false;
        cancel();
        recoverUntil = Math.max(until, end + extraTicks);
        owedLink = link;
    }

    /** The guard goes up: it cuts the hit in progress like {@link #loseWeapon}, and what was asked for before it. */
    public void giveWay() {
        if (active || buffered || critical != null) loseWeapon();
    }

    /**
     * The weapon is gone, or one of another kind is in the hand: like {@link #cancel}, but no other hit
     * starts until this one would have ended, so that changing weapons does not skip the recovery.
     */
    public void loseWeapon() {
        long until = active ? hitStart + hit.durationTicks() : recoverUntil;
        long link = active ? hitStart + spec.link() : owedLink;
        cancel();
        recoverUntil = until;
        owedLink = link;
    }

    /**
     * Cancels only what the press {@code seq} caused. True if that was the hit in progress; a press
     * that was still waiting is dropped without touching the hit, and any other number does nothing.
     */
    public boolean cancelSeq(int seq) {
        if (active && activeSeq == seq) {
            boolean laterPress = buffered;
            Behind evenLater = behind;
            buffered = false;
            behind = null;
            cancel();
            buffered = laterPress;
            behind = evenLater;
            return true;
        }
        if (behind != null && behind.seq == seq) behind = null;
        if (buffered && bufferedSeq == seq) nextWaits(bufferedAt);
        if (critical != null && criticalSeq == seq) critical = null;
        return false;
    }

    /**
     * On the player's own side, with the new core: the server made another strike of the press {@code seq}. The one in
     * progress becomes that one, begun when it did, so that the next one waits as long here as there. One that has landed
     * does not land again. One that still waits here, because the two sides do not tick at the same moment, will be that one.
     *
     * @return whether anything changed in the strike in progress
     */
    public boolean correct(int seq, Move other, int place, MoveTable table) {
        if (!newRules || other == Move.CRITICAL || !table.moves().contains(other) || place < 0 || place >= table.places()) return false;
        if (buffered && bufferedSeq == seq) {
            bufferedOrder = new StrikeOrder(other, place, bufferedTimed);
            bufferedTold = true;
            return false;
        }
        if (!active || activeSeq != seq || move == other && hitIndex == place) return false;
        places = table.places(); // A critical may have been the first of all.
        air.corrected(move, other, place);
        become(other, place, numbers(other, place, table));
        if (impactDone) lastMove = other;
        return true;
    }

    private static boolean blocked(Set<ComboFlag> flags, MoveTable table, ComboTuning t) {
        return !t.enabled() || flags.stream().anyMatch(f -> BLOCKING.contains(f) && (table == null || !BUSY.contains(f)));
    }

    /** Whether something other than a hit in progress still holds a press back. */
    private boolean waits(long now, Set<ComboFlag> flags, boolean newCore) {
        // A contact that nobody has read yet: the next hit would hide its numbers.
        boolean unread = newRules && impactDone && (cutShort && cutAt == now
                || pending.stream().anyMatch(e -> e.type() == ComboEvent.Type.IMPACT));
        return unread || now < recoverUntil || flags.contains(ComboFlag.DASHING)
                || newCore && flags.stream().anyMatch(BUSY::contains);
    }

    /** Whether the hit in progress gives way before its end to what was asked for. */
    private boolean leavesEarly(long now) {
        return buffered && (bufferedTimed && now - hitStart >= spec.link() || now >= leapFrom
                || newRules && move == Move.SILENT && now - hitStart >= spec.windup() + spec.active());
    }

    private void start(long now, int seq, StrikeOrder order, MoveTable table, boolean onBeat, ComboTuning t,
            boolean server) {
        places = table == null ? t.hitCount() : table.places();
        nextHit = now - lastEnd <= t.chainWindow(server) ? nextHit % places : 0;
        int place = order.move() == Move.AIR ? air.next() : Math.min(order.place(), nextHit);
        memory = t.chainWindowTicks();
        MoveSpec numbers = table == null ? MoveSpec.of(t.hit(place)) : numbers(order.move(), place, table);
        begin(now, seq, order.move(), order.move() == Move.CRITICAL ? CRITICAL : place, numbers, table != null);
        timed = onBeat;
    }

    private MoveSpec numbers(Move kind, int place, MoveTable table) {
        MoveSpec numbers = table.spec(kind, kind == Move.CHAIN || kind == Move.AIR ? place : 0);
        if (kind == Move.SILENT) return numbers.landingAt(silentContact);
        return kind.harderThird() && place == THIRD ? numbers.harder(THIRD_BONUS) : numbers;
    }

    private void become(Move kind, int index, MoveSpec numbers) {
        hitIndex = index;
        move = kind;
        spec = numbers;
        hit = numbers.hit();
        repeated = kind.ofMovement() && kind == lastMove;
    }

    private void startCritical(long now, Set<ComboFlag> flags, ComboTuning t) {
        if (blocked(flags, null, t)) {
            dropCritical();
            return;
        }
        MoveSpec numbers = critical;
        critical = null;
        begin(now, criticalSeq, Move.CRITICAL, CRITICAL, numbers, criticalNewRules);
    }

    private void begin(long now, int seq, Move kind, int index, MoveSpec numbers, boolean newCore) {
        previousSeq = activeSeq;
        previousEnd = hit == null ? now : hitStart + hit.durationTicks();
        previousLink = hit == null ? now : hitStart + spec.link();
        become(kind, index, numbers);
        air.gave(kind);
        leapFrom = Long.MAX_VALUE;
        newRules = newCore;
        timed = false;
        cutShort = false;
        struck.clear();
        connected = false;
        hitStart = now;
        activeSeq = seq;
        begun++;
        active = true;
        impactDone = false;
        emit(ComboEvent.Type.STARTED);
    }

    private void impactIfDue(long now) {
        long at = now - hitStart;
        if (!impactDone && at >= hit.impactTick()) {
            impact(now);
        } else if (impactDone && now > cutAt && at < spec.windup() + spec.active()) {
            cutAt = now;
            if (spec.cutsAgain(at - spec.windup())) struck.clear();
            emit(ComboEvent.Type.ACTIVE);
        }
    }

    private void impact(long now) {
        impactDone = true;
        lastMove = move;
        cutAt = now;
        emit(ComboEvent.Type.IMPACT);
    }

    private void end(long now) {
        emit(ComboEvent.Type.ENDED);
        active = false;
        lastEnd = now;
        nextHit = placeAfter(true);
    }

    /** The place in the combo that follows the hit in progress. One cut before its contact is still to be made. */
    private int placeAfter(boolean made) {
        return switch (move.place()) {
            case TAKES -> made ? (hitIndex + 1) % places : hitIndex;
            case KEEPS -> nextHit;
            case RESETS -> 0;
        };
    }

    private void emitDropped() {
        emit(ComboEvent.Type.DROPPED, hitIndex, bufferedSeq, bufferedOrder.move());
    }

    private void emit(ComboEvent.Type type) { emit(type, hitIndex, activeSeq, move); }

    private void emit(ComboEvent.Type type, int hitNumber, int seq, Move kind) {
        pending.add(new ComboEvent(type, hitNumber, seq, kind));
    }
}
