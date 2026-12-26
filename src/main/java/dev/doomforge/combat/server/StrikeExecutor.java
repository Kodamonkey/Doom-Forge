package dev.doomforge.combat.server;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.core.ArcResult;
import dev.doomforge.combat.core.ArcRule;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.CriticalTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.StrikeMath;
import dev.doomforge.combat.core.TargetFacts;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.core.Deed;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.server.ServerEdge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Lands one combo hit: finds the targets and hurts them, in the order of {@code Player.attack} and with
 * the same public pieces, but without its recharge bar, falling criticals or slowdown.
 */
public final class StrikeExecutor {
    private static final int LAST_HIT_OF_DEFAULT_COMBO = 2;

    private StrikeExecutor() {
    }

    /**
     * What came of a hit.
     *
     * @param hurt  some target took damage
     * @param rival one of them fights the player: it counts for the streak
     * @param turnedBack somebody parried it or threw it back with a guard: it goes no further
     */
    public record Landed(boolean hurt, boolean rival, boolean turnedBack) {
        private static final Landed NOTHING = new Landed(false, false, false);
    }

    /** Hit number {@code hit} (from 0) of the combo, or {@link ComboState#CRITICAL}, with the numbers of {@code spec}. */
    public static Landed strike(ServerPlayer player, int hit, HitSpec spec, ComboTuning tuning, CriticalTuning critical) {
        ServerLevel level = player.serverLevel();
        boolean finisher = hit == ComboState.CRITICAL;
        double reach = player.entityInteractionRange() + tuning.reachBonus();
        List<LivingEntity> targets = targets(player, level, reach, tuning);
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
        boolean swinging = CombatAttachments.data(player).combo.active();
        for (int i = 0; i < targets.size(); i++) {
            LivingEntity target = targets.get(i);
            // Fires the attack event, so protection mods can refuse this target.
            if (!CommonHooks.onPlayerAttackTarget(player, target)) {
                continue;
            }
            // The first one is the principal.
            float base = i == 0 ? hitDamage + weapon.getItem().getAttackDamageBonus(target, hitDamage, source)
                    : secondaryDamage;
            float amount = EnchantmentHelper.modifyDamage(level, weapon, target, source, base);
            if (amount <= 0) {
                continue;
            }
            if (finisher) {
                Stagger.close(target); // Before it answers: losing its posture to this one opens it again.
            }
            BlowResult answer = Blows.ask(player, target, finisher ? BlowKind.CRITICAL : BlowKind.COMBO, Math.max(0, hit),
                    i == 0);
            if (answer != BlowResult.LANDS) {
                if (answer == BlowResult.PARRIED || i == 0) {
                    turnedBack = true; // The blade goes no further.
                    break;
                }
                continue;
            }
            if (finisher && target instanceof ServerPlayer defender) {
                ServerGuard.breakBeforeCritical(defender, player, source);
            }
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            float taken = wound(player, target, source, amount, spec.knockback(), Mth.sin(yaw), -Mth.cos(yaw),
                    finisher ? critical.staggerTicks() : 0);
            if (taken < 0) {
                if (swinging && !CombatAttachments.data(player).combo.active()) {
                    turnedBack = true; // By another player's guard or parry.
                    break;
                }
                refused = true;
                continue;
            }
            rival |= Blows.isRival(player, target);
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
        player.awardStat(Stats.DAMAGE_DEALT, Math.round(healthTaken * 10.0F));
        return new Landed(true, rival, turnedBack);
    }

    /**
     * Hurts one target with a blow of the weapon in hand and does all that follows from it.
     *
     * @param knockback before enchantments, away from ({@code fromX}, {@code fromZ})
     * @param stagger   ticks, for an ordinary mob
     * @return the health it lost, or -1 if it could not be hurt
     */
    static float wound(ServerPlayer player, LivingEntity target, DamageSource source, float amount, float knockback,
            double fromX, double fromZ, int stagger) {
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
        push(player, level, target, source, knockback, fromX, fromZ);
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

    /** Who the hit reaches: the principal first, then the secondaries. */
    private static List<LivingEntity> targets(ServerPlayer player, ServerLevel level, double reach, ComboTuning tuning) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Map<Integer, LivingEntity> byId = new HashMap<>();
        List<TargetFacts> facts = new ArrayList<>();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach + 1),
                e -> canStrike(player, e))) {
            AABB box = e.getBoundingBox();
            Vec3 aim = aimPoint(box, eye, look, reach);
            boolean visible = player.hasLineOfSight(e) || clear(player, level, eye, aim);
            byId.put(e.getId(), e);
            facts.add(new TargetFacts(e.getId(), vec(aim.subtract(eye)), Math.sqrt(box.distanceToSqr(eye)), visible,
                    secondaryEligible(player, e)));
        }
        ArcResult result = ArcRule.select(vec(look), reach, facts, tuning);
        List<LivingEntity> out = new ArrayList<>();
        if (result.hitsAnything()) {
            out.add(byId.get(result.principal()));
            for (int id : result.secondaries()) {
                out.add(byId.get(id));
            }
        }
        return out;
    }

    /**
     * Armor stands are left out: the attack button hits them the vanilla way. So is the ender dragon,
     * which is not pickable as a whole: its box is far bigger than its body, and only its parts are hit.
     * Players who cannot be harmed (PvP off, own team) must not take the place of a real target.
     */
    static boolean canStrike(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && e.isAttackable() && e.isPickable() && !e.isSpectator() && e != player.getVehicle()
                && !(e instanceof ArmorStand) && !(e instanceof Player other && !player.canHarmPlayer(other));
    }

    /**
     * Who may be hit without being aimed at: monsters, players and whatever is attacking the player;
     * never allies, own pets or villagers. {@code hurt} itself refuses players when PvP is off.
     */
    private static boolean secondaryEligible(ServerPlayer player, LivingEntity e) {
        return !isFriend(player, e) && Blows.isRival(player, e);
    }

    /** Whoever a blow that is not aimed must never hurt. */
    static boolean isFriend(ServerPlayer player, LivingEntity e) {
        return player.isAlliedTo(e) || e instanceof AbstractVillager
                || e instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID());
    }

    /** Where the look enters the box, or else the point of the box next to where the look passes it. */
    private static Vec3 aimPoint(AABB box, Vec3 eye, Vec3 look, double reach) {
        if (box.contains(eye)) {
            return eye;
        }
        return box.clip(eye, eye.add(look.scale(reach))).orElseGet(() -> {
            Vec3 beside = eye.add(look.scale(eye.distanceTo(box.getCenter())));
            return new Vec3(Mth.clamp(beside.x, box.minX, box.maxX), Mth.clamp(beside.y, box.minY, box.maxY),
                    Mth.clamp(beside.z, box.minZ, box.maxZ));
        });
    }

    /** No block between the two points. Covers a target whose eyes are hidden but whose body is not. */
    static boolean clear(ServerPlayer player, ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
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

    /** One use per hit that connects, however many targets it reached. */
    static void wearWeapon(ServerPlayer player, ItemStack weapon, LivingEntity target) {
        ItemStack before = weapon.copy();
        if (weapon.hurtEnemy(target, player)) {
            weapon.postHurtEnemy(target, player);
        }
        if (weapon.isEmpty() && !before.isEmpty()) {
            EventHooks.onPlayerDestroyItem(player, before, InteractionHand.MAIN_HAND);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
    }

    private static Vec vec(Vec3 v) {
        return new Vec(v.x, v.y, v.z);
    }
}
