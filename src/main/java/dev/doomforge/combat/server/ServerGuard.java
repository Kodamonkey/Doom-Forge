package dev.doomforge.combat.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.anim.net.PlayerAnimPayload;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.DamageTags;
import dev.doomforge.combat.GuardPose;
import dev.doomforge.combat.SteelOption;
import dev.doomforge.combat.GuardPress;
import dev.doomforge.combat.core.BlowFacts;
import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.Defended;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.combat.core.GuardMath;
import dev.doomforge.combat.core.GuardState;
import dev.doomforge.combat.core.GuardTuning;
import dev.doomforge.combat.core.Parry;
import dev.doomforge.combat.core.UnheardParries;
import dev.doomforge.combat.net.GuardOutcomePayload;
import dev.doomforge.combat.net.GuardOutcomePayload.Outcome;
import dev.doomforge.combat.net.GuardPayload;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.MakesBlows;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.core.Deed;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.saga.core.Act;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.stamina.Stamina;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server authority over guard and parry (fights design, section 6). {@link DefenseListener} asks it. */
public final class ServerGuard {
    private ServerGuard() {
    }

    /** Network entry point. */
    public static void onButton(ServerPlayer player, GuardPayload payload) {
        player.resetLastActionTime();
        CombatData data = CombatAttachments.data(player);
        if (payload.change() == GuardPayload.Change.RELEASE) {
            data.guard.hold(false);
            return;
        }
        data.strikeAfterBlow();
        // The hands are free: like a press of the attack, it says that whatever was being charged is over.
        SorceryAttachments.charge(player).clear();
        data.guard.hold(true);
        long now = player.level().getGameTime();
        if (payload.change() == GuardPayload.Change.PRESS && !GuardState.busy(flags(player), GuardConfig.guard())) {
            ServerForms.cutShort(player);
            GuardPress.apply(player, data, now, ServerDelay.made(player, payload.tick()));
            Doing.guards(player, GuardConfig.guard().parryTicks() + steady(player));
        }
        update(player, now);
    }

    /** Every tick, once the combo has moved on. */
    static void tick(ServerPlayer player) {
        long now = player.level().getGameTime();
        update(player, now);
        CombatData data = CombatAttachments.data(player);
        data.pose.update(now, data.guard.stance(), data.striking(), data.seenKind, onlookers(player));
    }

    private static void update(ServerPlayer player, long now) {
        CombatData data = CombatAttachments.data(player);
        GuardPress.tick(player, data, now);
        data.guard.update(now, flags(player), data.striking(), GuardConfig.guard());
    }

    private static Set<ComboFlag> flags(ServerPlayer player) {
        long now = player.level().getGameTime();
        return CombatFacts.readForGuard(player, ServerCombat.holdingSpell(player, now), now);
    }

    /** Whether a blow that lands now would be parried. */
    static boolean parries(ServerPlayer player, DamageSource source) {
        if (!facts(player, source).parryable() || !faces(player, source.getEntity().position())) {
            return false;
        }
        long now = player.level().getGameTime();
        update(player, now);
        return ServerConfig.newCore() ? judge(player, now) != Parry.NONE
                : CombatAttachments.data(player).guard.parries(now, GuardConfig.guard().parryTicks() + steady(player));
    }

    /** How well a blow that {@link #parries} stops is parried; {@link Parry#NONE} without the new core. */
    static Parry parriesNow(ServerPlayer player) {
        return ServerConfig.newCore() ? judge(player, player.level().getGameTime()) : Parry.NONE;
    }

    private static int steady(ServerPlayer player) {
        return Abilities.has(player, Ability.STEADY_PULSE) ? GuardConfig.steadyTicks() : 0;
    }

    /** How well a blow that lands now is parried, with the new core. */
    private static Parry judge(ServerPlayer player, long now) {
        return CombatAttachments.data(player).guard.judge(now, steady(player), GuardConfig.guard());
    }

    /** Whether the raised guard would stop it. */
    static boolean blocks(ServerPlayer player, DamageSource source) {
        if (!facts(player, source).guardable() || !faces(player, source.getEntity().position())) {
            return false;
        }
        long now = player.level().getGameTime();
        update(player, now);
        return CombatAttachments.data(player).guard.up(now, GuardConfig.guard());
    }

    private static BlowFacts facts(ServerPlayer player, DamageSource source) {
        boolean byHand = source.getEntity() instanceof LivingEntity attacker && attacker != player
                && source.getDirectEntity() == attacker;
        Strikes.Landing own = Strikes.landing(source);
        if (own != null) {
            // One of our warned blows says itself what stops it.
            return new BlowFacts(byHand, false, false, false, !own.blow().guardable(), !own.blow().parryable());
        }
        return new BlowFacts(byHand, source.is(DamageTypeTags.IS_PROJECTILE), source.is(DamageTypeTags.IS_EXPLOSION),
                source.is(Tags.DamageTypes.IS_MAGIC),
                source.is(DamageTags.UNBLOCKABLE) || source.is(DamageTypeTags.BYPASSES_SHIELD)
                        || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY),
                source.is(DamageTags.UNPARRYABLE));
    }

    private static boolean faces(ServerPlayer player, Vec3 from) {
        return GuardMath.inFront(player.getYRot(), from.x - player.getX(), from.z - player.getZ(),
                GuardConfig.guard().coneDegrees());
    }

    /** A blow was parried: its attacker reels and the streak is full. */
    static void parry(ServerPlayer player, DamageSource source) {
        CombatData data = CombatAttachments.data(player);
        GuardTuning tuning = GuardConfig.guard();
        long now = player.level().getGameTime();
        Defended seen = Strikes.seen(player, source);
        Parry how = !ServerConfig.newCore() ? Parry.NONE : seen != null ? seen.parry() : judge(player, now);
        data.guard.markParried(how);
        data.streak.charge(now, critical(player));
        ServerCombat.showStreak(player);
        // A blow that waited may find them striking already, and the strike is what is seen.
        if (!ServerConfig.newCore() || !data.combo.active()) {
            data.pose.moment(now, GuardPose.Moment.PARRY, data.seenKind, onlookers(player));
        }
        LivingEntity attacker = (LivingEntity) source.getEntity();
        if (how == Parry.NONE) {
            data.defended(now, attacker.getId());
            PacketDistributor.sendToPlayer(player,
                    new GuardOutcomePayload(Outcome.PARRIED, 0, ComboState.NO_PRESS, attacker.getId()));
        } else {
            // The free hands and the counter wait for the player to know, or a click they still hold would come out only here.
            UnheardParries.One news = data.parried(now, attacker.getId());
            PacketDistributor.sendToPlayer(player,
                    new GuardOutcomePayload(Outcome.PARRIED, 0, news.started(), attacker.getId(), news.number()));
        }
        Blows.showParry(player.serverLevel(), player, Blows.contact(player, attacker), how);
        int stagger = tuning.staggerTicks() + Trophies.longerStagger(player);
        Stagger.apply(attacker, stagger);
        Trophies.parried(player);
        Deeds.done(player, Deed.PARRY);
        Doing.guards(player, how == Parry.PERFECT ? Act.Kind.JUST_PARRY : Act.Kind.PARRY, attacker, true);
        if (attacker instanceof ReactsToBlows rival) {
            rival.onParried(player);
        } else if (attacker instanceof ServerPlayer other) {
            ServerCombat.recoil(other, stagger, true);
        }
        if (how != Parry.NONE) {
            DefenseRewards.parried(player, attacker, how);
        }
    }

    /** A blow on the guard: it costs stamina, and with too little the guard gives way. */
    static void block(ServerPlayer player, DamageSource source, float amount) {
        CombatData data = CombatAttachments.data(player);
        GuardTuning tuning = GuardConfig.guard();
        long now = player.level().getGameTime();
        // Vanilla would not have let this one hurt: it came too soon after another. It is stopped for free.
        if (amount <= 0 || ignored(player, source, amount)) {
            return;
        }
        float damage = !source.scalesWithDifficulty() ? amount : switch (player.level().getDifficulty()) {
            case EASY -> GuardMath.undoEasy(amount);
            case HARD -> GuardMath.undoHard(amount);
            default -> amount;
        };
        float discount = Abilities.has(player, Ability.FIRM_GUARD) ? GuardConfig.firmDiscount() : 0.0F;
        LivingEntity attacker = (LivingEntity) source.getEntity();
        float dearer = attacker instanceof MakesBlows own ? own.guardCost() : 1;
        boolean holds = Stamina.spendOnGuard(player, dearer * GuardMath.cost(damage, discount, tuning));
        Doing.guards(player, Act.Kind.GUARD, attacker, holds);
        if (holds) {
            ServerLevel level = player.serverLevel();
            Vec3 at = Blows.contact(player, attacker);
            Blows.light(level, player, at, SteelOption.Kind.BLOCK);
            CombatSounds.GUARD.play(level, at);
            data.pose.moment(now, GuardPose.Moment.BLOCK, data.seenKind, onlookers(player));
            PacketDistributor.sendToPlayer(player, new GuardOutcomePayload(Outcome.BLOCKED, 0, ComboState.NO_PRESS));
        } else {
            shatter(player, attacker);
        }
        // What cannot be parried came from afar: there is no hand there to throw back.
        if (attacker instanceof ServerPlayer other && !source.is(DamageTags.UNPARRYABLE)) {
            CombatSounds.BOUNCE.play(player.serverLevel(), player.position());
            ServerCombat.recoil(other, tuning.bounceTicks(), false);
        }
    }

    /** The guard gives way: no cover for a while. */
    static void shatter(ServerPlayer player, LivingEntity attacker) {
        CombatData data = CombatAttachments.data(player);
        int ticks = GuardConfig.guard().breakTicks();
        data.guard.shatterFor(player.level().getGameTime(), ticks);
        data.pose.forget(onlookers(player));
        AnimNetwork.show(player, CombatClips.REELING, false);
        PacketDistributor.sendToPlayer(player, new GuardOutcomePayload(Outcome.BROKEN, ticks, ComboState.NO_PRESS));
        ServerLevel level = player.serverLevel();
        Vec3 at = Blows.contact(player, attacker);
        Blows.light(level, player, at, SteelOption.Kind.BREAK);
        CombatSounds.GUARD_BREAK.play(level, at);
    }

    /** A critical goes through a player's guard and breaks it; it can still be parried. */
    static void breakBeforeCritical(ServerPlayer defender, ServerPlayer attacker, DamageSource blow) {
        if (DefenseListener.choose(defender, blow) == Defense.GUARD) {
            shatter(defender, attacker);
        }
    }

    /** Someone alive hurt the player, with a hit or with what they threw: the streak is over. */
    static void hurt(ServerPlayer player, DamageSource source, float amount) {
        if (amount > 0 && source.getEntity() instanceof LivingEntity attacker && attacker != player
                && !source.is(DamageTypes.THORNS) && !player.isDamageSourceBlocked(source)
                && !ignored(player, source, amount)) {
            CombatAttachments.data(player).streak.lose();
            ServerCombat.showStreak(player);
        }
    }

    private static boolean ignored(ServerPlayer player, DamageSource source, float amount) {
        return GuardMath.ignoredByVanilla(player.invulnerableTime, source.is(DamageTypeTags.BYPASSES_COOLDOWN), amount,
                player.lastHurt);
    }

    static CriticalTuning critical(ServerPlayer player) {
        return GuardConfig.critical(CombatWeapons.kind(player.getMainHandItem()));
    }

    private static GuardPose.Stage onlookers(ServerPlayer player) {
        return new GuardPose.Stage() {
            @Override
            public void play(String clip) {
                AnimNetwork.show(player, clip, false);
            }

            @Override
            public void stop(String clip) {
                AnimNetwork.stop(player, clip);
            }
        };
    }

    /** Whoever comes into view of a raised guard sees it. */
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer holder && event.getEntity() instanceof ServerPlayer watcher) {
            CombatData data = CombatAttachments.data(holder);
            if (data.pose.shown() != null) {
                PacketDistributor.sendToPlayer(watcher, new PlayerAnimPayload(holder.getId(),
                        CombatClips.guard(data.seenKind), false, 0, 0, false));
            }
        }
    }
}
