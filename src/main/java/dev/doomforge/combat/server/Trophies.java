package dev.doomforge.combat.server;

import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.StrikeMath;
import dev.doomforge.combat.core.TrophyTuning;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.config.TrophyConfig;
import dev.doomforge.foe.GroundWave;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.WaveRing;
import dev.doomforge.gear.GearItems;
import dev.doomforge.sorcery.ArcaneCut;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.server.ServerEdge;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/** What a blow sets off besides its own damage: the gifts of the guardians' weapons, and the cut of the Arcane Edge. */
final class Trophies {
    /** Tilt of the cut, as the swing that throws it: the third hit comes down, the critical goes round. */
    private static final float THIRD_HIT_ROLL = 28;
    private static final float CRITICAL_ROLL = -12;
    private static final float WAVE_KNOCKBACK = 0.3F;
    /** How far above the floor a blow in the air still shakes it. */
    private static final double WAVE_DROP = 1.5;

    private Trophies() {
    }

    /** Whether this hit of the combo throws the arcane cut, with what the player holds now. */
    static boolean throwsCut(ServerPlayer player, int hit) {
        return TrophyTuning.throwsCut(hit, ServerEdge.strikes(player), player.getMainHandItem().is(GearItems.LAST_BLADE));
    }

    /** At the moment of the blow, whether it found anybody or not, unless somebody turned it back. */
    static void swung(ServerPlayer player, int hit) {
        if (throwsCut(player, hit)) {
            ArcaneCut.launch(player, player.getLookAngle(), ServerConfig.sorcery().edge().cutDamage(),
                    hit == ComboState.CRITICAL ? CRITICAL_ROLL : THIRD_HIT_ROLL);
        }
        if (hit == ComboState.CRITICAL) {
            shakeGround(player);
        }
    }

    /** A blow of the weapon in hand hurt somebody. Once for each blow, however many it reached. */
    static void connected(ServerPlayer player) {
        if (player.getMainHandItem().is(GearItems.VEILED_NEEDLE)) {
            SorceryAttachments.state(player).addEssence(TrophyConfig.tuning().needleEssence(), SorceryStats.tuning(player));
            player.syncData(SorceryAttachments.STATE);
        }
    }

    /** Ticks added to how long the attacker reels from a parry. */
    static int longerStagger(ServerPlayer player) {
        return player.getMainHandItem().is(GearItems.OATH) ? TrophyConfig.tuning().oathStaggerTicks() : 0;
    }

    static void parried(ServerPlayer player) {
        if (!player.getMainHandItem().is(GearItems.OATH)) {
            return;
        }
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(TrophyConfig.tuning().oathHeal());
            // One at each side and low: before the eyes they would hide the rival.
            Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90).scale(0.6);
            for (int way = -1; way <= 1; way += 2) {
                player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX() + side.x * way, player.getY(0.45),
                        player.getZ() + side.z * way, 1, 0.05, 0.05, 0.05, 0);
            }
        }
    }

    /** The wave of the Anvilbreaker, from the feet of whoever swings it. It is jumped over like any other. */
    static void shakeGround(ServerPlayer player) {
        ItemStack weapon = player.getMainHandItem();
        TrophyTuning tuning = TrophyConfig.tuning();
        if (!weapon.is(GearItems.ANVILBREAKER) || tuning.waveReach() <= 0) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 feet = player.position();
        BlockHitResult floor = level.clip(new ClipContext(feet.add(0, 0.1, 0), feet.add(0, -WAVE_DROP, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (floor.getType() == HitResult.Type.MISS) {
            return;
        }
        // What the weapon is worth now, whatever is in the hand when the wave arrives.
        float damage = StrikeMath.shareOf((float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), tuning.waveDamage());
        Vec3 centre = floor.getLocation();
        GroundWave.start(level, player, centre, new WaveRing(tuning.waveReach(), tuning.waveSpeed()),
                one -> waveTouches(player, weapon, centre, damage, one));
    }

    private static void waveTouches(ServerPlayer player, ItemStack weapon, Vec3 centre, float damage, LivingEntity one) {
        if (player.isRemoved() || !StrikeTargets.canStrike(player, one) || StrikeTargets.isFriend(player, one)
                || !Blows.isRival(player, one) || !CommonHooks.onPlayerAttackTarget(player, one)) {
            return;
        }
        DamageSource source = CombatDamage.shockwave(player.serverLevel(), player);
        float amount = EnchantmentHelper.modifyDamage(player.serverLevel(), weapon, one, source, damage);
        if (amount > 0 && Blows.ask(player, one, BlowKind.COMBO) == BlowResult.LANDS) {
            StrikeExecutor.wound(player, one, source, amount, WAVE_KNOCKBACK, centre.x - one.getX(), centre.z - one.getZ(), 0, true);
        }
    }
}
