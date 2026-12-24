package dev.doomforge.combat.server;

import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.core.ArcResult;
import dev.doomforge.combat.core.ArcRule;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.HitSpec;
import dev.doomforge.combat.core.StrikeMath;
import dev.doomforge.combat.core.TargetFacts;
import dev.doomforge.sorcery.core.Vec;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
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

    /** Hit number {@code hit} (from 0) of the combo. True if some target took damage. */
    public static boolean strike(ServerPlayer player, int hit, ComboTuning tuning) {
        ServerLevel level = player.serverLevel();
        HitSpec spec = tuning.hit(hit);
        double reach = player.entityInteractionRange() + tuning.reachBonus();
        List<LivingEntity> targets = targets(player, level, reach, tuning);
        if (targets.isEmpty()) {
            return false;
        }

        ItemStack weapon = player.getMainHandItem();
        DamageSource source = CombatDamage.strike(level, player);
        float hitDamage = StrikeMath.hitDamage((float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), spec);
        float secondaryDamage = StrikeMath.secondaryDamage(hitDamage, tuning.secondaryFraction(),
                (float) player.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO));
        LivingEntity firstHurt = null;
        float healthTaken = 0;
        boolean refused = false;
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
            float healthBefore = target.getHealth();
            Vec3 velocityBefore = target.getDeltaMovement();
            if (!target.hurt(source, amount)) {
                refused = true;
                continue;
            }
            // Vanilla tells a player where the blow came from along with its own knockback, which strikes skip.
            target.indicateDamage(player.getX() - target.getX(), player.getZ() - target.getZ());
            push(player, level, weapon, target, source, spec);
            if (target instanceof ServerPlayer victim && victim.hurtMarked) {
                // Like vanilla: the victim's own client moves them; the server keeps its velocity.
                victim.connection.send(new ClientboundSetEntityMotionPacket(victim));
                victim.hurtMarked = false;
                victim.setDeltaMovement(velocityBefore);
            }
            EnchantmentHelper.doPostAttackEffects(level, target, source);
            player.setLastHurtMob(target);
            float taken = healthBefore - target.getHealth();
            if (taken > 2.0F) {
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY(0.5), target.getZ(),
                        (int) (taken * 0.5), 0.1, 0.0, 0.1, 0.2);
            }
            healthTaken += Math.max(0, taken);
            if (firstHurt == null) {
                firstHurt = target;
            }
        }
        if (firstHurt == null) {
            if (refused) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return false;
        }

        wearWeapon(player, weapon, firstHurt);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                hit == LAST_HIT_OF_DEFAULT_COMBO ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        player.sweepAttack();
        player.causeFoodExhaustion(0.1F);
        player.awardStat(Stats.DAMAGE_DEALT, Math.round(healthTaken * 10.0F));
        return true;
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
    private static boolean canStrike(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && e.isAttackable() && e.isPickable() && !e.isSpectator() && e != player.getVehicle()
                && !(e instanceof ArmorStand) && !(e instanceof Player other && !player.canHarmPlayer(other));
    }

    /**
     * Who may be hit without being aimed at: monsters, players and whatever is attacking the player;
     * never allies, own pets or villagers. {@code hurt} itself refuses players when PvP is off.
     */
    private static boolean secondaryEligible(ServerPlayer player, LivingEntity e) {
        if (player.isAlliedTo(e) || e instanceof AbstractVillager
                || e instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID())) {
            return false;
        }
        return e instanceof Enemy || e instanceof Player || e instanceof Mob mob && mob.getTarget() == player;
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
    private static boolean clear(ServerPlayer player, ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }

    private static void push(ServerPlayer player, ServerLevel level, ItemStack weapon, LivingEntity target,
            DamageSource source, HitSpec spec) {
        float enchanted = EnchantmentHelper.modifyKnockback(level, weapon, target, source,
                (float) player.getAttributeValue(Attributes.ATTACK_KNOCKBACK));
        float strength = StrikeMath.knockback(spec, enchanted);
        if (strength > 0) {
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            target.knockback(strength, Mth.sin(yaw), -Mth.cos(yaw));
        }
    }

    /** One use per hit that connects, however many targets it reached. */
    private static void wearWeapon(ServerPlayer player, ItemStack weapon, LivingEntity target) {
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
