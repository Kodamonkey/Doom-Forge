package dev.doomforge.combat.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.AirStrikes;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.Forms;
import dev.doomforge.combat.Openings;
import dev.doomforge.combat.Silence;
import dev.doomforge.combat.core.AirString;
import dev.doomforge.combat.core.AskedOpenings;
import dev.doomforge.combat.core.ComboEvent;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.DelayMeter;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.MoveTable;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.PressResult;
import dev.doomforge.combat.core.SilentStrike;
import dev.doomforge.combat.core.StrikeChoice;
import dev.doomforge.combat.core.StrikeOrder;
import dev.doomforge.combat.core.ToldPresses;
import dev.doomforge.combat.core.twinblades.SecondEdge;
import dev.doomforge.combat.net.ComboCorrectedPayload;
import dev.doomforge.combat.net.ComboPressPayload;
import dev.doomforge.combat.net.ComboRejectedPayload;
import dev.doomforge.combat.net.CriticalPayload;
import dev.doomforge.combat.net.GuardOutcomePayload;
import dev.doomforge.combat.net.ParryHeardPayload;
import dev.doomforge.combat.net.StrikeLandedPayload;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.saga.core.Act;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SpellClips;
import dev.doomforge.sorcery.SpellHands;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server authority over the combo: runs the same rules as the client and lands the hits (design 11.2). */
public final class ServerCombat {
    /** From centre to centre, as far as whoever gives a blow that can be parried may be. */
    private static final double BLOWS_FROM = 6;

    private ServerCombat() {
    }

    /** Network entry point. */
    public static void onPress(ServerPlayer player, ComboPressPayload payload) {
        player.resetLastActionTime();
        long now = player.level().getGameTime();
        CombatData data = CombatAttachments.data(player);
        data.strikeAfterBlow();
        data.waited = 0;
        if (ServerConfig.newCore() && payload.order() != null && payload.order().move() == Move.ANSWER
                && waitsForBlow(player, data, data.afterParry.answers(now, ServerConfig.combat().serverSlackTicks()),
                () -> press(player, data, payload))) {
            return;
        }
        press(player, data, payload);
    }

    private static void press(ServerPlayer player, CombatData data, ComboPressPayload payload) {
        long now = player.level().getGameTime();
        applyCuts(player, data);
        if (payload.order() == null || !ServerForms.over(player, data) || press(player, data, payload, now) == PressResult.IGNORED) {
            reject(player, payload.seq());
        }
    }

    /**
     * With the new core: the player's own side saw the parry and the strike that comes after it is here already, but the
     * blow itself still waits for the furthest of its players. Beginning the strike now would lower the guard.
     *
     * @param given a parry from before may be what they strike after; not while the guard is still about to parry
     */
    private static boolean waitsForBlow(ServerPlayer player, CombatData data, boolean given, Runnable strike) {
        if (given && ServerGuard.parriesNow(player) == Parry.NONE || !blowComes(player)) {
            return false;
        }
        long asked = player.level().getGameTime();
        data.afterBlow = () -> {
            data.waited = (int) (player.level().getGameTime() - asked);
            strike.run();
        };
        // The click may be here before the blow, which then waits in its turn.
        data.afterBlowUntil = asked + ServerConfig.combat().serverSlackTicks() + DelayMeter.AT_MOST;
        return true;
    }

    private static boolean blowComes(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(BLOWS_FROM),
                mob -> Strikes.nearlyLands(mob, player, ServerConfig.combat().serverSlackTicks())).isEmpty();
    }

    private static PressResult press(ServerPlayer player, CombatData data, ComboPressPayload payload, long now) {
        ComboTuning tuning = CombatWeapons.tuning(player);
        if (ServerConfig.newCore()) {
            MoveTable table = CombatWeapons.moves(player);
            StrikeOrder told = payload.order();
            boolean flew = told.move().ofTheAir();
            StrikeChoice.Facts facts = strikeFacts(player, data, table, told.move(),
                    flew ? tuning.serverSlackTicks() : -tuning.serverSlackTicks(), now);
            if (told.move() == Move.ANSWER) {
                data.knowsOfParry(now);
                facts.sinceParry = data.afterParry.since(now, tuning.serverSlackTicks());
            }
            ServerSilence.read(player, data, facts, table, payload.seq(), told.move() == Move.SILENT ? payload.foe() : Silence.NOBODY,
                    SilentStrike.FORGIVEN, now);
            int offset = StrikeChoice.offset(told.move(), facts, tuning.serverSlackTicks());
            StrikeChoice.Strike strike = StrikeChoice.strike(facts, offset);
            StrikeOrder order = new StrikeOrder(strike.move(), told.place(), told.timed());
            PressResult result = data.combo.press(now, payload.seq(), order, payload.after(),
                    CombatFacts.read(player, holdingSpell(player, now), now), table, tuning, true);
            if (result != PressResult.IGNORED) {
                data.told.add(payload.seq(), told, payload.tick(), offset, strike.row(), payload.foe());
            }
            if (result == PressResult.STARTED) {
                correct(player, data, payload.seq(), data.combo.move(), data.combo.hitIndex(), false);
            }
            return result;
        }
        // The client never sends a press while it charges, and tells nobody when it cancels a charge:
        // a press means that the charge is over.
        SorceryAttachments.charge(player).clear();
        return data.combo.press(now, payload.seq(), payload.startOver(),
                CombatFacts.read(player, holdingSpell(player, now), now), tuning, true);
    }

    /** With the new core: a press became this strike here. If its player made another one of it, they see this one too. */
    private static void correct(ServerPlayer player, CombatData data, int seq, Move move, int place, boolean kept) {
        ToldPresses.Correction news = data.told.became(seq, move, place, kept);
        if (news != null) {
            PacketDistributor.sendToPlayer(player, new ComboCorrectedPayload(seq, news.row(), move, place, news.tick()));
        }
    }

    /** Never a critical: whoever wants one asks for it with {@link #onCritical}, and any other shows another strike. */
    private static StrikeChoice.Facts strikeFacts(ServerPlayer player, CombatData data, MoveTable table, Move told, int slack,
            long now) {
        StrikeChoice.Facts facts = AirStrikes.facts(player, data, table, false, false, slack, now);
        facts.held = told == Move.SLAM; // Only they know how long the button has been down.
        return facts;
    }

    /**
     * Network entry point: a critical starts on the player's own side. The attack button was still down when a hit
     * ended, with the streak full; or, with the new core, they clicked on somebody open.
     */
    public static void onCritical(ServerPlayer player, CriticalPayload payload) {
        player.resetLastActionTime();
        CombatData data = CombatAttachments.data(player);
        data.strikeAfterBlow();
        data.waited = 0;
        if (ServerConfig.newCore() && payload.since() == AskedOpenings.GUESSED
                && waitsForBlow(player, data, Openings.grants(player, payload.open(), data.afterParry.opening(payload.open()))
                || data.afterParry.answers(player.level().getGameTime(), ServerConfig.combat().serverSlackTicks()),
                () -> critical(player, data, payload))) {
            return;
        }
        critical(player, data, payload);
    }

    private static void critical(ServerPlayer player, CombatData data, CriticalPayload payload) {
        applyCuts(player, data);
        CriticalTuning critical = ServerGuard.critical(player);
        boolean guessed = ServerConfig.newCore() && payload.since() == AskedOpenings.GUESSED;
        long since = guessed ? data.afterParry.opening(payload.open()) : payload.since();
        boolean granted = ServerConfig.newCore() && Openings.grants(player, payload.open(), since);
        if (guessed) {
            if (!granted) {
                strikeInstead(player, data, payload);
                return;
            }
            data.knowsOfParry(player.level().getGameTime());
        }
        if (!ServerForms.nearlyOver(player, data) || unheard(player, data) || !granted && !data.streak.charged(critical)
                || !Stamina.state(player).covers(critical.cost() - Stamina.late())) {
            if (ServerConfig.newCore()) {
                data.combo.withdraw(payload.instead()); // Gone on the player's own side: nobody would see it.
            }
            reject(player, payload.seq());
            Stamina.sync(player); // The client already took the cost off its own bar.
            return;
        }
        ServerForms.over(player, data);
        data.openFoe = granted ? payload.open() : CriticalPayload.NOBODY; // Not before: one that was granted may still be waiting to be paid for.
        data.openSince = since;
        if (ServerConfig.newCore()) {
            data.combo.awaitCritical(CombatWeapons.moves(player).spec(Move.CRITICAL, 0), payload.seq(), payload.instead(),
                    granted);
        } else {
            // This press came earlier and may have started already.
            data.combo.cancelSeq(payload.instead());
            data.combo.requestCritical(critical.hit(), payload.seq());
        }
    }

    /**
     * With the new core: the player struck with a critical whoever they had just parried, before hearing that it had not
     * opened anybody. The click is still worth a strike, which takes the place of that one there.
     */
    private static void strikeInstead(ServerPlayer player, CombatData data, CriticalPayload payload) {
        long now = player.level().getGameTime();
        ComboTuning tuning = CombatWeapons.tuning(player);
        MoveTable table = CombatWeapons.moves(player);
        data.combo.withdraw(payload.instead());
        data.knowsOfParry(now);
        StrikeChoice.Facts facts = strikeFacts(player, data, table, Move.CRITICAL, -tuning.serverSlackTicks(), now);
        facts.sinceParry = data.afterParry.since(now, tuning.serverSlackTicks());
        StrikeChoice.Strike strike = StrikeChoice.choose(facts);
        PressResult result = ServerForms.over(player, data)
                ? data.combo.press(now, payload.seq(), new StrikeOrder(strike.move(), 0, false),
                CombatFacts.read(player, holdingSpell(player, now), now), table, tuning, true) : PressResult.IGNORED;
        Stamina.sync(player); // The client already took the cost off its own bar.
        if (result == PressResult.IGNORED) {
            reject(player, payload.seq());
            return;
        }
        data.told.add(payload.seq(), new StrikeOrder(Move.CRITICAL, 0, false), now, 0, strike.row());
        if (result == PressResult.STARTED) {
            correct(player, data, payload.seq(), data.combo.move(), data.combo.hitIndex(), false);
        }
    }

    /** Network entry point: a strike has landed on the player's own side, and what they do next is about to cut it. */
    public static void onLanded(ServerPlayer player, StrikeLandedPayload payload) {
        CombatData data = CombatAttachments.data(player);
        data.strikeAfterBlow();
        applyCuts(player, data);
        long now = player.level().getGameTime();
        // One that waited began here that much later.
        if (data.combo.landedAlready(payload.seq(), now, ServerConfig.combat().serverSlackTicks() + data.waited,
                CombatFacts.read(player, holdingSpell(player, now), now))) {
            play(player, data, CombatWeapons.tuning(player), now, data.combo.news());
        }
    }

    /** Network entry point, with the new core: the player's own side knows of a parry, and what it gives counts from now. */
    public static void onParryHeard(ServerPlayer player, ParryHeardPayload payload) {
        CombatData data = CombatAttachments.data(player);
        applyCuts(player, data);
        data.heardOfParry(payload.parry(), player.level().getGameTime());
    }

    /**
     * With the new core: something stopped this player for longer than the slack, and their own side does not know it
     * yet. When it does it takes its critical back, so that one is not kept for later.
     */
    private static boolean unheard(ServerPlayer player, CombatData data) {
        return ServerConfig.newCore()
                && data.combo.owes(player.level().getGameTime() + ServerConfig.combat().serverSlackTicks());
    }

    /**
     * Someone stopped this player's blow by hand: it goes no further, the next one is the first of the combo and it
     * takes longer to come. A parry holds the player besides, without guard; the dash is always free.
     */
    static void recoil(ServerPlayer player, int ticks, boolean parried) {
        long now = player.level().getGameTime();
        CombatData data = CombatAttachments.data(player);
        // With the new core also one that has just been cut short and whose last cuts are landing.
        boolean ofForm = ServerConfig.newCore() ? data.form.lands() : data.form.active();
        if (!parried && ofForm && !data.form.bounces()) {
            return; // The small cuts of a storm go on over a guard.
        }
        int seq = data.combo.active() ? data.combo.activeSeq()
                : ServerConfig.newCore() && ofForm ? data.form.seq() : ComboState.NO_PRESS;
        int debt = ofForm ? data.formDebt(now) : 0;
        data.turnedBack = true;
        data.form.stop();
        data.second.cancel();
        data.combo.interrupt(now, ticks + debt);
        if (parried) {
            data.guard.breakFor(now, ticks);
        }
        AnimNetwork.show(player, parried ? CombatClips.REELING : CombatClips.BOUNCE, false);
        PacketDistributor.sendToPlayer(player, new GuardOutcomePayload(
                parried ? GuardOutcomePayload.Outcome.CUT : GuardOutcomePayload.Outcome.BOUNCED, ticks, seq));
    }

    /** Tells the player and everyone watching how long the streak is. */
    static void showStreak(ServerPlayer player) {
        int hits = CombatAttachments.data(player).streak.hits();
        if (CombatAttachments.streak(player) != hits) {
            player.setData(CombatAttachments.STREAK, hits);
        }
    }

    static void reject(ServerPlayer player, int seq) {
        PacketDistributor.sendToPlayer(player, new ComboRejectedPayload(seq));
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long now = player.level().getGameTime();
        ComboTuning tuning = CombatWeapons.tuning(player);
        CombatData data = CombatAttachments.data(player);
        applyCuts(player, data);
        if (data.afterBlow != null && (now >= data.afterBlowUntil || !blowComes(player))) {
            data.strikeAfterBlow();
        }
        ServerForms.tick(player, data, CombatFacts.read(player, holdingSpell(player, now), now), now);
        if (ServerConfig.newCore()) {
            data.keepPlace(now);
            int waiting = data.combo.waitingSeq();
            StrikeChoice.Facts facts = strikeFacts(player, data, CombatWeapons.moves(player), data.told.move(waiting), 0, now);
            facts.launching = waiting != ComboState.NO_PRESS && waiting == data.liftSeq;
            facts.sinceParry = data.told.move(waiting) == Move.ANSWER ? data.afterParry.since(now, tuning.serverSlackTicks())
                    : data.afterParry.sinceKnown(now);
            if (data.told.move(waiting) == Move.SILENT) {
                ServerSilence.read(player, data, facts, CombatWeapons.moves(player), waiting, data.told.foe(waiting), 0, now);
            }
            StrikeChoice.Strike strike = StrikeChoice.strike(facts, data.told.offset(waiting));
            data.combo.choose(strike.move());
            data.told.row(waiting, strike.row());
        }
        play(player, data, tuning, now, data.combo.tick(now, CombatFacts.read(player, holdingSpell(player, now), now), tuning, true));
        for (SecondEdge.Echo echo : data.second.due(now)) {
            ServerForms.echo(player, data, echo, tuning);
        }
        if (CombatSounds.whistles(data.combo, now)) {
            slash(player, data.combo.move().likeHit(data.combo.hitIndex()), data);
        }
        ServerSilence.tick(player, data);
        data.streak.tick(now, ServerGuard.critical(player));
        showStreak(player);
        ServerGuard.tick(player);
    }

    /** What the strikes have just done, for real: the blows, and what everyone else sees. */
    private static void play(ServerPlayer player, CombatData data, ComboTuning tuning, long now, List<ComboEvent> events) {
        for (ComboEvent e : events) {
            switch (e.type()) {
                case STARTED -> {
                    if (e.move() == Move.SILENT) {
                        ServerSilence.starts(player, data, e.seq());
                    }
                    data.shownStrike = Forms.strikeClip(player, data, e.move(), e.hit());
                    // Already cut by a dash or a spell, whose clip everyone else is watching.
                    if (ComboEvent.cancelled(events, e.seq())) {
                        if (e.critical()) {
                            Stamina.sync(player); // It was never paid for here.
                        }
                        break;
                    }
                    if (e.critical() && !payCritical(player, data)) {
                        Stamina.sync(player);
                        data.combo.cancelSeq(e.seq());
                        break;
                    }
                    data.feet.struck(e.move(), now);
                    if (e.move() == Move.SILENT) {
                        ServerSilence.begins(player, data, now);
                    }
                    if (e.move() == Move.ANSWER
                            || e.critical() && data.openFoe >= 0 && data.afterParry.opening(data.openFoe) == data.openSince) {
                        data.afterParry.spend();
                    }
                    if (e.move() == Move.SLAM) {
                        setFall(player, Math.min(player.getDeltaMovement().y, -AirString.SLAM_FALL));
                        ServerLift.bringDown(player);
                    }
                    if (!e.critical()) {
                        correct(player, data, e.seq(), e.move(), e.hit(), true);
                    }
                    // Attacking gives up what is left of the dash's i-frames (design 7.3).
                    MobilityAttachments.state(player).endIFrames(now);
                    // Everyone watching this player, but not the player, whose client already plays it.
                    HitSpec spec = data.combo.hit();
                    AnimNetwork.show(player, data.shownStrike, spec.impactTick(), spec.durationTicks());
                }
                case IMPACT -> {
                    Doing.begins(player, What.STRIKE, Act.Kind.of(e.move()), data.combo.timed());
                    if (e.move() == Move.SILENT) {
                        ServerSilence.land(player, data, now);
                        break;
                    }
                    if (!ServerConfig.newCore()) {
                        slash(player, e.hit(), data);
                    }
                    if (!land(player, data, tuning, now).turnedBack()) {
                        Trophies.swung(player, e.move().likeHit(e.hit()));
                        if (Forms.doubled(player, data, e.move())) {
                            data.second.follow(now, e.hit(), data.combo.hit(), data.combo.hitStart());
                            data.secondOf = data.combo.spec();
                        }
                    }
                }
                case ACTIVE -> land(player, data, tuning, now);
                case CANCELLED -> {
                    AnimNetwork.stop(player, data.shownStrike);
                    data.second.cancel();
                    if (e.move() == Move.SILENT) {
                        ServerSilence.cut(player, data);
                    }
                    // Usually the client cut it too, and ignores this; a stun may only be known here.
                    reject(player, e.seq());
                }
                case DROPPED -> {
                    reject(player, e.seq());
                    if (e.critical()) {
                        Stamina.sync(player); // It was never paid for here.
                    }
                }
                case ENDED -> {
                    if (ServerConfig.newCore() && SorceryAttachments.charge(player).spell() == Spell.BOLT) {
                        // Still in the hand: the hit only covered its gesture.
                        AnimNetwork.show(player, SpellClips.charge(Spell.BOLT), SpellClips.offHand(player));
                    }
                }
            }
        }
    }

    /** The streak and the stamina go when it starts, and do not come back if it misses. */
    private static boolean payCritical(ServerPlayer player, CombatData data) {
        CriticalTuning critical = ServerGuard.critical(player);
        if (!earnsCritical(player, data, critical) || !Stamina.spend(player, critical.cost())) {
            return false;
        }
        if (grantedOpening(player, data)) {
            Stagger.close((LivingEntity) player.level().getEntity(data.openFoe), data.openSince); // One critical for each opening.
        }
        data.spentHits = data.streak.hits();
        data.streak.lose();
        showStreak(player);
        return true;
    }

    /** The critical in progress is another strike after all: what it cost comes back. The opening has been used. */
    static void giveBackCritical(ServerPlayer player, CombatData data) {
        Stamina.restore(player, ServerGuard.critical(player).cost());
        data.streak.giveBack(data.spentHits, player.level().getGameTime());
        showStreak(player);
    }

    /** With the streak full, or for nothing against somebody open. */
    private static boolean earnsCritical(ServerPlayer player, CombatData data, CriticalTuning critical) {
        return data.streak.charged(critical) || grantedOpening(player, data);
    }

    private static boolean grantedOpening(ServerPlayer player, CombatData data) {
        return ServerConfig.newCore() && Openings.remains(player, data.openFoe, data.openSince);
    }

    private static StrikeExecutor.Landed land(ServerPlayer player, CombatData data, ComboTuning tuning, long now) {
        CriticalTuning critical = ServerGuard.critical(player);
        boolean finisher = data.combo.hitIndex() == ComboState.CRITICAL;
        StrikeExecutor.Landed landed = StrikeExecutor.strike(player, data.combo, tuning, critical);
        if (landed.hurt()) {
            Trophies.connected(player);
            data.feet.hit();
            if (data.combo.move() == Move.AIR) {
                setFall(player, AirString.lift(data.combo.hitIndex(), player.getDeltaMovement().y));
                player.resetFallDistance();
            }
        }
        if (finisher) {
            if (landed.hurt() && Abilities.has(player, Ability.DEEP_FINISH)) {
                Stamina.restore(player, critical.deepStamina());
            }
        } else if (landed.rival()) {
            data.streak.connect(now, critical);
            showStreak(player);
        }
        return landed;
    }

    /** The server's copy of a player falls on its own too: see ServerMobility.request. */
    private static void setFall(ServerPlayer player, double y) {
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, y, v.z);
    }

    /** The player does not get it: their client already played it. */
    private static void slash(ServerPlayer player, int hit, CombatData data) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), CombatSounds.SLASH,
                SoundSource.PLAYERS, CombatSounds.SLASH_VOLUME, CombatSounds.slashPitch(hit, data.seenKind));
    }

    static void applyCuts(ServerPlayer player, CombatData data) {
        if (data.cutsForm(SorceryAttachments.state(player).castCount(), CombatWeapons.kind(player.getMainHandItem()))) {
            ServerForms.cutBy(player, data, CombatWeapons.kind(player.getMainHandItem()) != data.seenKind);
        }
        if (ServerConfig.newCore()) {
            data.applyCuts(player.level().getGameTime(), SorceryAttachments.state(player).castCount(),
                    CombatWeapons.kind(player.getMainHandItem()), CombatWeapons.moves(player).spellGrace());
            return;
        }
        data.applyCuts(MobilityAttachments.state(player).lastDashStart(),
                SorceryAttachments.state(player).castCount(), SorceryAttachments.charge(player).count(),
                CombatWeapons.kind(player.getMainHandItem()));
    }

    /** A cancelled charge may tell the server nothing: its mark counts until the next press or until it is too old. */
    static boolean holdingSpell(ServerPlayer player, long now) {
        if (FarnessField.isUp(player)) {
            return true;
        }
        SorceryAttachments.ChargeMark mark = SorceryAttachments.charge(player);
        if (mark.spell() == null || SpellHands.leaveSwordFree(mark.spell())) {
            return false;
        }
        SorceryTuning tuning = ServerConfig.sorcery();
        int longest = mark.spell() == Spell.CONVERGENCE ? tuning.convergence().cancelTicks() : tuning.boltCancelTicks();
        return now - mark.startOf(mark.spell()) <= longest + tuning.chargeSlackTicks();
    }
}
