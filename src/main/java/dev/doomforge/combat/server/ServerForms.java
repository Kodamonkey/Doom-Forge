package dev.doomforge.combat.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.Forms;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.StrikeMath;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormChoice;
import dev.doomforge.combat.core.twinblades.FormRules;
import dev.doomforge.combat.core.twinblades.FormRun;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.combat.core.twinblades.SecondEdge;
import dev.doomforge.combat.net.FormPayload;
import dev.doomforge.combat.net.GuardOutcomePayload;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.saga.core.Act;
import dev.doomforge.sorcery.server.ServerEdge;
import dev.doomforge.stamina.Stamina;
import dev.doomforge.twinblades.TwinBladesSounds;
import dev.doomforge.twinblades.WindCut;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server authority over the forms of the twin blades branch: checks what the client says it began with the same rule, takes the
 * stamina and lands each cut through the same pieces as any other strike. {@link ServerCombat} drives it.
 */
public final class ServerForms {
    /** Blocks further that an enemy may be here than where the client saw it. */
    private static final double SLACK = 0.5;
    private static final double LOOKS_FOR_PLAYERS = 5;
    private static final int MILLIS_PER_TICK = 50;
    /** However far the client is, it is not believed about what happened longer ago than this. */
    private static final int MOST_LATE_TICKS = 8;
    /** The same with the new core, which is made for 6 ticks each way. */
    private static final int MOST_LATE_TICKS_NEW_CORE = 12;
    /** A dash or a guard may be heard of this many ticks before its time: what the client saw land before it, lands. */
    private static final int EARLY = 1;
    private static final Toll NO_TOLL = new Toll(0, 0);

    private ServerForms() {
    }

    /**
     * One cut that lands now.
     *
     * @param index     which one of its form or of its chain, from 0
     * @param share     of the damage of the weapon
     * @param knockback before enchantments; with none, they add nothing either
     * @param since     when what it belongs to began
     * @param bounces   a guard throws it back
     */
    private record Cut(BlowKind kind, int index, float share, float knockback, @Nullable Toll toll, long since, boolean bounces) {}

    /** What the weapon is worth: for the flying cut, when it left the hand. */
    public record Edge(ItemStack weapon, float damage, float light, float sweep, long since) {
        static Edge of(ServerPlayer player, long since) {
            return new Edge(player.getMainHandItem(), (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE),
                    ServerEdge.bonus(player), (float) player.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO), since);
        }
    }

    // Beginning and end.

    /** Network entry point. */
    public static void onPress(ServerPlayer player, FormPayload payload) {
        player.resetLastActionTime();
        CombatData data = CombatAttachments.data(player);
        ServerCombat.applyCuts(player, data);
        if (payload.form() == null) {
            ServerCombat.reject(player, payload.seq());
            return;
        }
        long now = player.level().getGameTime();
        data.asked = new CombatData.Asked(payload.form(), payload.seq(), covered(player, data, now), now);
        answer(player, data, now);
    }

    private static boolean covered(ServerPlayer player, CombatData data, long now) {
        return data.guard.held() && !data.guard.broken(now) && !GuardState.busy(
                CombatFacts.readForGuard(player, ServerCombat.holdingSpell(player, now), now), GuardConfig.guard());
    }

    /** Lets what was asked for begin, refuses it, or waits a moment for what this side has not seen end yet. */
    private static void answer(ServerPlayer player, CombatData data, long now) {
        CombatData.Asked asked = data.asked;
        if (ServerConfig.newCore() && data.form.active() && data.form.left(now) == 0) {
            over(player, data); // On the player's own side it has ended: this one may go a tick behind.
        }
        Set<ComboFlag> flags = CombatFacts.read(player, ServerCombat.holdingSpell(player, now), now);
        ComboTuning tuning = CombatWeapons.tuning(player);
        boolean waits = FormRules.waits(data.form, data.combo, flags, now);
        if (waits && !Forms.stops(flags) && now - asked.at() < tuning.serverSlackTicks() + 1) {
            return;
        }
        data.asked = null;
        FormChoice.Facts facts = Forms.facts(player, data, Forms.known(player), asked.covered(),
                data.streak.charged(ServerGuard.critical(player)), Stamina.state(player).amount() + Stamina.late(),
                Forms.nearestAt(player, SLACK, e -> Blows.isRival(player, e) || Forms.looksLikeRival(e)), now);
        // A client does not know who may not be harmed: it saw somebody there, and its form comes out, on nobody.
        for (Player near : player.level().getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(LOOKS_FOR_PLAYERS),
                e -> e != player && !e.isSpectator())) {
            facts.foeAt = Math.min(facts.foeAt, Forms.away(player, near));
        }
        int late = tuning.serverSlackTicks() + Math.min(player.connection.latency() / MILLIS_PER_TICK,
                ServerConfig.newCore() ? MOST_LATE_TICKS_NEW_CORE : MOST_LATE_TICKS);
        if (waits || Forms.stops(flags) || !FormChoice.allows(asked.form(), facts, late, SLACK)
                || !Stamina.spend(player, FormSpec.of(asked.form()).stamina())) {
            ServerCombat.reject(player, asked.seq());
            Stamina.sync(player); // The client already took the cost off its own bar.
            return;
        }
        start(player, data, asked.form(), asked.seq(), now);
    }

    private static void start(ServerPlayer player, CombatData data, Form form, int seq, long now) {
        FormSpec spec = FormSpec.of(form);
        // Whoever goes through an enemy tells where they are at the end of each tick: this side goes one behind.
        if (spec.crossing() == 0) {
            data.form.start(now, form, seq);
        } else if (ServerConfig.newCore()) {
            data.form.startBehind(now, form, seq);
        } else {
            data.form.start(now + 1, form, seq);
        }
        data.formConnected = false;
        data.formFoe = -1;
        Doing.forms(player);
        if (form == Form.COUNTER_EDGE) {
            data.formFoe = data.defendedBy;
            data.forgetDefence();
        }
        if (spec.spendsStreak()) {
            data.streak.lose();
            ServerCombat.showStreak(player);
        }
        MobilityAttachments.state(player).endIFrames(now);
        AnimNetwork.show(player, Forms.clip(form), false);
        if (data.form.startedAt() == now) {
            TwinBladesSounds.tick(player, form, 0);
        }
    }

    /** Every tick, before the combo moves on. */
    static void tick(ServerPlayer player, CombatData data, Set<ComboFlag> flags, long now) {
        FormRun run = data.form;
        if (run.owes()) {
            landOwed(player, data, flags, now);
        }
        if (run.active() && Forms.stops(flags)) {
            if (Forms.landsFirst(run, flags, now)) {
                cutShort(player);
            } else {
                stop(player, data);
            }
        }
        if (run.active()) {
            TwinBladesSounds.tick(player, run.form(), now - run.startedAt());
            land(player, data, run.tick(now));
        }
        if (data.asked != null) {
            answer(player, data, now);
        }
    }

    /**
     * A spell has gone out, or another kind of weapon is in the hand. The player's own side lets no spell out before the
     * blow of a crossing, so one heard of during it came after that.
     */
    static void cutBy(ServerPlayer player, CombatData data, boolean disarmed) {
        if (!disarmed && data.form.crosses(player.level().getGameTime())) {
            cutShort(player);
        } else {
            stop(player, data);
        }
    }

    /** Something cut it, and here is where it is known first. */
    static void stop(ServerPlayer player, CombatData data) {
        if (data.form.active()) {
            int seq = data.form.seq();
            AnimNetwork.stop(player, Forms.clip(data.form.form()));
            data.cutForm(player.level().getGameTime());
            ServerCombat.reject(player, seq);
        }
    }

    /**
     * The player has begun a dash, a roll or a guard, which on their side has cut the form already: also one that has
     * not begun here yet, and then it never does.
     */
    public static void cutShort(ServerPlayer player) {
        CombatData data = CombatAttachments.data(player);
        if (data.asked != null) {
            ServerCombat.reject(player, data.asked.seq());
            data.asked = null;
            Stamina.sync(player); // It was never paid for here.
        }
        if (!data.form.active()) {
            return;
        }
        long now = player.level().getGameTime();
        int debt = data.formDebt(now);
        AnimNetwork.stop(player, Forms.clip(data.form.form()));
        landLast(player, data, now);
        data.combo.interrupt(now, debt);
    }

    /**
     * The player has begun the next strike, so on their side the form is over.
     *
     * @return false if it cannot be: too much of it is left
     */
    static boolean over(ServerPlayer player, CombatData data) {
        if (!nearlyOver(player, data)) {
            return false;
        }
        landLast(player, data, player.level().getGameTime());
        return true;
    }

    /** What the player saw land before they cut it lands. Whoever throws one of those back throws this form back. */
    private static void landLast(ServerPlayer player, CombatData data, long now) {
        try {
            land(player, data, data.form.cutShort(now, EARLY, CombatWeapons.tuning(player).serverSlackTicks()));
        } finally {
            if (!data.form.owes()) {
                data.form.stop();
            }
        }
    }

    /**
     * The blow of a crossing that was cut long before it. Without the daggers, or for somebody who may not strike now,
     * there is none. A spell takes nothing from it: see {@link Forms#landsFirst}.
     */
    private static void landOwed(ServerPlayer player, CombatData data, Set<ComboFlag> flags, long now) {
        if (data.seenKind != WeaponKind.LIGHT || Forms.stops(flags) && !flags.contains(ComboFlag.HOLDING_SPELL)) {
            data.form.stop();
            return;
        }
        List<FormRun.Step> blow = data.form.owed(now);
        if (!blow.isEmpty()) {
            try {
                land(player, data, blow);
            } finally {
                data.form.stop();
            }
        }
    }

    /** Whether it {@link #over can be}, without ending it: what is refused does not take its last ticks away. */
    static boolean nearlyOver(ServerPlayer player, CombatData data) {
        return data.form.nearlyOver(player.level().getGameTime(), CombatWeapons.tuning(player).serverSlackTicks() + 1);
    }

    /** Nothing of this may go on somewhere else. */
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatData data = CombatAttachments.data(player);
            data.form.stop();
            data.second.cancel();
            data.asked = null;
            data.forgetDefence();
        }
    }

    // Defence.

    /** This player got out of a blow of {@code attacker} with a dash: it may be answered with a counter. */
    static void dodged(ServerPlayer player, DamageSource source) {
        if (source.getEntity() instanceof LivingEntity attacker && attacker != player && Abilities.has(player, Ability.COUNTER_EDGE)) {
            CombatAttachments.data(player).defended(player.level().getGameTime(), attacker.getId());
            PacketDistributor.sendToPlayer(player, new GuardOutcomePayload(GuardOutcomePayload.Outcome.DODGED, 0,
                    ComboState.NO_PRESS, attacker.getId()));
        }
    }

    // Cuts.

    private static void land(ServerPlayer player, CombatData data, List<FormRun.Step> steps) {
        Form form = data.form.form();
        long since = data.form.startedAt();
        for (FormRun.Step step : steps) {
            if (step.ended()) {
                continue;
            }
            if (form == Form.WIND_BLADE) {
                WindCut.launch(player, Edge.of(player, since));
                continue;
            }
            FormSpec spec = FormSpec.of(form);
            HitSpec hit = spec.hit(step.contact());
            Toll toll = Toll.of(spec.contacts().get(step.contact()).posture());
            boolean last = step.contact() == spec.contacts().size() - 1;
            Cut cut = new Cut(BlowKind.FORM, step.contact(), hit.damageFraction(), hit.knockback(), toll, since, last);
            LivingEntity foe = Forms.living(player.level(), data.formFoe);
            Doing.goesOn(player, What.FORM, Act.Kind.of(form));
            strike(player, data, Forms.reached(player, spec, foe, e -> Blows.isRival(player, e)), cut, !spec.spendsStreak());
            if (data.turnedBack) {
                return;
            }
        }
    }

    /** The other blade repeats a hit of the chain. */
    static void echo(ServerPlayer player, CombatData data, SecondEdge.Echo echo, ComboTuning tuning) {
        TwinBladesSounds.play(player, TwinBladesSounds.ECHO);
        if (!player.isAlive() || data.secondOf == null) {
            return;
        }
        HitSpec spec = echo.spec();
        strike(player, data, StrikeTargets.reached(player, data.secondOf, 0, tuning, e -> Blows.isRival(player, e)),
                new Cut(BlowKind.SECOND_EDGE, echo.hit(), spec.damageFraction(), spec.knockback(), null, echo.since(), false),
                false);
    }

    private static void strike(ServerPlayer player, CombatData data, List<LivingEntity> targets, Cut cut, boolean streak) {
        ServerLevel level = player.serverLevel();
        DamageSource source = CombatDamage.strike(level, player);
        Edge edge = Edge.of(player, cut.since);
        LivingEntity firstHurt = null;
        boolean rival = false;
        float taken = 0;
        data.turnedBack = false;
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        for (int i = 0; i < targets.size() && !data.turnedBack; i++) {
            LivingEntity target = targets.get(i);
            boolean principal = i == 0;
            float lost = wound(player, data, target, source, edge, cut, principal, Mth.sin(yaw), -Mth.cos(yaw));
            if (lost >= 0) {
                rival |= Blows.isRival(player, target);
                Doing.reaches(player, cut.kind == BlowKind.FORM ? What.FORM : What.STRIKE, target);
                taken += lost;
                firstHurt = firstHurt == null ? target : firstHurt;
            }
        }
        if (firstHurt == null) {
            return;
        }
        player.awardStat(Stats.DAMAGE_DEALT, Math.round(taken * 10.0F));
        if (cut.kind != BlowKind.FORM) {
            return; // The hit it follows has been counted.
        }
        if (!data.formConnected) {
            data.formConnected = true;
            connected(player, data, edge.weapon, firstHurt, streak && rival);
        }
        if (cut.bounces) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK,
                    SoundSource.PLAYERS, 1.0F, 1.1F);
        } else {
            TwinBladesSounds.NICK.play(level, firstHurt.position());
        }
    }

    /** What counts once for each form, whoever and however many times it strikes. */
    private static void connected(ServerPlayer player, CombatData data, ItemStack weapon, LivingEntity target, boolean streak) {
        StrikeExecutor.wearWeapon(player, weapon, target);
        player.causeFoodExhaustion(0.1F);
        Trophies.connected(player);
        if (streak) {
            data.streak.connect(player.level().getGameTime(), ServerGuard.critical(player));
            ServerCombat.showStreak(player);
        }
    }

    /**
     * Asks one target and hurts it, in the order of {@link StrikeExecutor#strike}.
     *
     * @return the health it lost, or -1 if it was not hurt
     */
    private static float wound(ServerPlayer player, CombatData data, LivingEntity target, DamageSource source, Edge edge, Cut cut,
            boolean principal, double fromX, double fromZ) {
        // Fires the attack event, so protection mods can refuse this target.
        if (!CommonHooks.onPlayerAttackTarget(player, target)) {
            return -1;
        }
        float amount = amount(player, target, source, edge, cut.share, principal);
        if (amount <= 0) {
            return -1;
        }
        BlowResult answer = worth(data, cut.toll, cut.since, cut.kind == BlowKind.ARCANE_CUT
                ? () -> Blows.ask(player, target, cut.kind)
                : () -> Blows.ask(player, target, cut.kind, cut.index, principal && cut.bounces));
        if (answer != BlowResult.LANDS) {
            return -1;
        }
        return StrikeExecutor.wound(player, target, source, amount, cut.knockback, fromX, fromZ, 0, cut.knockback > 0);
    }

    /** Whoever is asked meanwhile can read what the cut is worth. */
    private static BlowResult worth(CombatData data, @Nullable Toll toll, long since, Supplier<BlowResult> asks) {
        data.worth = new CombatData.Worth(toll == null ? NO_TOLL : toll, since);
        try {
            return asks.get();
        } finally {
            data.worth = null;
        }
    }

    private static float amount(ServerPlayer player, LivingEntity target, DamageSource source, Edge edge, float share, boolean principal) {
        float plain = edge.damage + edge.light;
        if (principal) {
            plain += edge.weapon.getItem().getAttackDamageBonus(target, plain, source);
        }
        float enchanted = EnchantmentHelper.modifyDamage(player.serverLevel(), edge.weapon, target, source, plain);
        float hit = StrikeMath.shareOf(edge.damage, plain, share);
        if (!principal) {
            hit = StrikeMath.secondaryDamage(hit, CombatWeapons.tuning(player).secondaryFraction(), edge.sweep);
        }
        return hit + (enchanted - plain) * Math.min(1, share);
    }

    // The cut of air.

    /**
     * It touches somebody on its way.
     *
     * @param first nobody was hurt by it before
     * @return whether it hurt them; if not, it has met something that stops it
     */
    public static boolean windTouches(ServerPlayer player, WindCut cut, LivingEntity target, Edge edge, boolean first) {
        CombatData data = CombatAttachments.data(player);
        FormSpec.Contact contact = FormSpec.of(Form.WIND_BLADE).contacts().getFirst();
        DamageSource source = CombatDamage.shockwave(player.serverLevel(), player);
        double x = -cut.getDeltaMovement().x;
        double z = -cut.getDeltaMovement().z;
        float lost = wound(player, data, target, source, edge, new Cut(BlowKind.ARCANE_CUT, 0, contact.damage(), contact.knockback(),
                Toll.of(contact.posture()), edge.since, true), first, x, z);
        if (lost < 0) {
            return false;
        }
        player.awardStat(Stats.DAMAGE_DEALT, Math.round(lost * 10.0F));
        TwinBladesSounds.WIND_HIT.play(player.serverLevel(), target.position());
        if (first) {
            connected(player, data, edge.weapon, target, Blows.isRival(player, target));
        }
        return true;
    }
}
