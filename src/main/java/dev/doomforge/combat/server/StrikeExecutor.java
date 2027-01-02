package dev.doomforge.combat.server;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.StrikeMath;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.core.Deed;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.sorcery.server.ServerEdge;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Lands one combo hit: hurts whoever it reaches, in the order of {@code Player.attack} and with
 * the same public pieces, but without its recharge bar, falling criticals or slowdown.
 */
public final class StrikeExecutor {
    private static final int LAST_HIT_OF_DEFAULT_COMBO = 2;
    /** Second degree: 30 % slower. */
    private static final int SLOW = 1;

    private StrikeExecutor() {
    }

    /**
     * What came of a hit.
     *
     * @param hurt  some target took damage, the first of this hit
     * @param rival one of them fights the player: it counts for the streak
     * @param turnedBack somebody parried it or threw it back with a guard: it goes no further
     */
    public record Landed(boolean hurt, boolean rival, boolean turnedBack) {
        private static final Landed NOTHING = new Landed(false, false, false);
    }

    /**
     * The blade of the strike in progress cuts now. Whoever it has already reached is left alone, and what counts once
     * for each strike does not count again.
     */
    public static Landed strike(ServerPlayer player, ComboState combo, ComboTuning tuning, CriticalTuning critical) {
        ServerLevel level = player.serverLevel();
        int hit = combo.move().likeHit(combo.hitIndex());
        HitSpec spec = combo.hit();
        boolean finisher = hit == ComboState.CRITICAL;
        boolean again = combo.connected();
        boolean cutAgain = combo.cutConnected();
        List<LivingEntity> targets = StrikeTargets.reached(player, combo.spec(), combo.move().taller(), tuning,
                e -> Blows.isRival(player, e));
        targets.removeIf(e -> !combo.strikes(e.getId()));
        if (combo.move() == Move.LAUNCH) {
            // Whoever it was asked for goes up, also if the player looks at another one by now.
            targets.sort(Comparator.comparing(e -> e.getId() != CombatAttachments.data(player).liftFoe));
        }
        if (targets.isEmpty()) {
            return Landed.NOTHING;
        }

        ItemStack weapon = player.getMainHandItem();
        DamageSource source = CombatDamage.strike(level, player);
        float hitDamage = StrikeMath.hitDamage((float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), spec);
        if (finisher && Abilities.has(player, Ability.DEEP_FINISH)) {
            hitDamage *= critical.deepDamage();
        }
        hitDamage += ServerEdge.bonus(player);
        float secondaryDamage = StrikeMath.secondaryDamage(hitDamage,
                finisher ? critical.othersShare() : tuning.secondaryFraction(),
                (float) player.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO));
        LivingEntity firstHurt = null;
        float healthTaken = 0;
        boolean refused = false;
        boolean rival = false;
        boolean turnedBack = false;
        boolean swinging = combo.active();
        for (int i = 0; i < targets.size(); i++) {
            LivingEntity target = targets.get(i);
            // Fires the attack event, so protection mods can refuse this target.
            if (!CommonHooks.onPlayerAttackTarget(player, target)) {
                continue;
            }
            // The first one is the principal.
            boolean principal = i == 0 && !cutAgain;
            float base = principal ? hitDamage + weapon.getItem().getAttackDamageBonus(target, hitDamage, source)
                    : secondaryDamage;
            float amount = EnchantmentHelper.modifyDamage(level, weapon, target, source, base);
            if (amount <= 0) {
                continue;
            }
            BlowResult answer = Blows.ask(player, target, BlowKind.of(combo.move()), Math.max(0, hit), principal);
            if (answer != BlowResult.LANDS) {
                if (answer == BlowResult.PARRIED || principal) {
                    turnedBack = true; // The blade goes no further.
                    break;
                }
                continue;
            }
            if (finisher && target instanceof ServerPlayer defender) {
                ServerGuard.breakBeforeCritical(defender, player, source);
            }
            boolean moves = ServerConfig.newCore() && ServerLift.moves(combo.move(), target, principal);
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            float taken = wound(player, target, source, amount, spec.knockback(), Mth.sin(yaw), -Mth.cos(yaw),
                    finisher ? critical.staggerTicks() : combo.spec().slow() > 0 ? 0 : combo.move().topples(), !moves);
            if (taken >= 0 && combo.spec().slow() > 0) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, combo.spec().slow(), SLOW), player);
            }
            if (moves && taken >= 0) {
                ServerLift.move(player, combo, target);
            }
            if (taken < 0) {
                if (swinging && !combo.active()) {
                    turnedBack = true; // By another player's guard or parry.
                    break;
                }
                refused = true;
                continue;
            }
            rival |= Blows.isRival(player, target);
            Doing.reaches(player, What.STRIKE, target);
            if (finisher) {
                player.crit(target);
            }
            healthTaken += taken;
            if (firstHurt == null) {
                firstHurt = target;
            }
        }
        if (firstHurt == null) {
            if (refused) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return new Landed(false, false, turnedBack);
        }

        player.awardStat(Stats.DAMAGE_DEALT, Math.round(healthTaken * 10.0F));
        if (again) {
            return new Landed(false, false, turnedBack);
        }
        wearWeapon(player, weapon, firstHurt);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                finisher || hit == LAST_HIT_OF_DEFAULT_COMBO ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        if (finisher) {
            CombatSounds.CRITICAL_HIT.play(level, player.position());
            Deeds.done(player, Deed.CRITICAL);
        }
        if (!Trophies.throwsCut(player, hit)) {
            player.sweepAttack(); // The cut is this swing drawn already, and in our own hand.
        }
        player.causeFoodExhaustion(0.1F);
        return new Landed(true, rival, turnedBack);
    }

    /**
     * Hurts one target with a blow of the weapon in hand and does all that follows from it.
     *
     * @param knockback before enchantments, away from ({@code fromX}, {@code fromZ})
     * @param stagger   ticks, for an ordinary mob
     * @param pushes    whether it moves them at all: if not, neither does an enchantment
     * @return the health it lost, or -1 if it could not be hurt
     */
    static float wound(ServerPlayer player, LivingEntity target, DamageSource source, float amount, float knockback,
            double fromX, double fromZ, int stagger, boolean pushes) {
        ServerLevel level = player.serverLevel();
        float healthBefore = target.getHealth();
        Vec3 velocityBefore = target.getDeltaMovement();
        if (!target.hurt(source, amount)) {
            return -1;
        }
        if (stagger > 0) {
            Blows.shake(target, stagger);
        }
        // Vanilla tells a player where the blow came from along with its own knockback, which strikes skip.
        target.indicateDamage(player.getX() - target.getX(), player.getZ() - target.getZ());
        if (pushes) {
            push(player, level, target, source, knockback, fromX, fromZ);
        }
        if (target instanceof ServerPlayer victim && victim.hurtMarked) {
            // Like vanilla: the victim's own client moves them; the server keeps its velocity.
            victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
            victim.hurtMarked = false;
            victim.setDeltaMovement(velocityBefore);
        }
        EnchantmentHelper.doPostAttackEffects(level, target, source);
        player.setLastHurtMob(target);
        float taken = Math.max(0, healthBefore - target.getHealth());
        if (taken > 2.0F) {
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY(0.5), target.getZ(),
                    (int) (taken * 0.5), 0.1, 0.0, 0.1, 0.2);
        }
        return taken;
    }

    private static void push(ServerPlayer player, ServerLevel level, LivingEntity target, DamageSource source,
            float knockback, double fromX, double fromZ) {
        float enchanted = EnchantmentHelper.modifyKnockback(level, player.getMainHandItem(), target, source,
                (float) player.getAttributeValue(Attributes.ATTACK_KNOCKBACK));
        float strength = StrikeMath.knockback(knockback, enchanted);
        if (strength > 0) {
            target.knockback(strength, fromX, fromZ);
        }
    }

    /**
     * One use per hit that connects, however many targets it reached.
     *
     * @param weapon the one that struck: for a cut that flew, the player may hold something else by now
     */
    static void wearWeapon(ServerPlayer player, ItemStack weapon, LivingEntity target) {
        boolean held = player.getMainHandItem() == weapon;
        ItemStack before = weapon.copy();
        if (weapon.hurtEnemy(target, player)) {
            if (held) {
                weapon.postHurtEnemy(target, player);
            } else {
                // Minecraft would show the pieces of whatever is in the hand now.
                weapon.hurtAndBreak(1, player.serverLevel(), player, broken -> player.level().playSound(null, player.getX(),
                        player.getY(), player.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 1.0F));
            }
        }
        if (weapon.isEmpty() && !before.isEmpty()) {
            EventHooks.onPlayerDestroyItem(player, before, held ? InteractionHand.MAIN_HAND : null);
            if (held) {
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
        }
    }
}
