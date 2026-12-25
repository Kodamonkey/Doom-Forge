package dev.doomforge.combat.server;

import dev.doomforge.DoomForge;
import dev.doomforge.combat.CombatParticles;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The only way for a player's blow, by hand or by magic, to reach someone who may answer it. Ask right before
 * the damage and deal it only if the answer is {@link BlowResult#LANDS}.
 */
public final class Blows {
    /** Too big to be shaken by a parry, a critical or a push. */
    public static final TagKey<EntityType<?>> UNSHAKEN = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "unshaken"));

    private Blows() {
    }

    /** A spell: it is stopped or not, but the caster's hands are far away. */
    public static BlowResult ask(ServerPlayer attacker, Entity target, BlowKind kind) {
        return ask(attacker, target, kind, WeaponKind.NORMAL, 0, false);
    }

    /**
     * A blow with the weapon in hand, whose attacker feels the answer: a parry cuts the hit and holds them, and a
     * guard makes it bounce.
     *
     * @param hit     which hit of the combo, from 0; 0 for anything else
     * @param bounces whether a guard throws the blade back: it is who the blow was aimed at
     */
    public static BlowResult ask(ServerPlayer attacker, Entity target, BlowKind kind, int hit, boolean bounces) {
        BlowResult result = ask(attacker, target, kind, CombatWeapons.kind(attacker.getMainHandItem()), hit, true);
        if (result == BlowResult.PARRIED) {
            ServerCombat.recoil(attacker, GuardConfig.guard().cutTicks(), true);
        } else if (result == BlowResult.BLOCKED && bounces) {
            ServerCombat.recoil(attacker, GuardConfig.guard().bounceTicks(), false);
        }
        return result;
    }

    private static BlowResult ask(ServerPlayer attacker, Entity target, BlowKind kind, WeaponKind weapon, int hit,
            boolean byHand) {
        if (!(target instanceof ReactsToBlows rival)) {
            return BlowResult.LANDS;
        }
        BlowResult result = rival.onBlow(attacker, kind, weapon, hit);
        if (result != BlowResult.LANDS) {
            showStopped(target, attacker, result == BlowResult.PARRIED, byHand);
        }
        return result;
    }

    /** Steel on steel in front of whoever stopped the blow. */
    private static void showStopped(Entity defender, ServerPlayer attacker, boolean parried, boolean byHand) {
        if (!(defender.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 at = contact(defender, attacker);
        if (parried) {
            showParry(level, at);
            return;
        }
        sparks(level, at);
        CombatSounds.GUARD.play(level, at);
        if (byHand) {
            CombatSounds.BOUNCE.play(level, at);
        }
    }

    static void showParry(ServerLevel level, Vec3 at) {
        level.sendParticles(CombatParticles.PARRY_FLASH.get(), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(CombatParticles.SPARK.get(), at.x, at.y, at.z, 10, 0.05, 0.05, 0.05, 0.28);
        for (CombatSounds.Cue cue : CombatSounds.PARRY) {
            cue.play(level, at);
        }
    }

    static void sparks(ServerLevel level, Vec3 at) {
        level.sendParticles(CombatParticles.SPARK.get(), at.x, at.y, at.z, 7, 0.05, 0.05, 0.05, 0.18);
    }

    /** Where a weapon held up by {@code defender} meets what comes from {@code other}: at the chest, an arm away. */
    static Vec3 contact(Entity defender, Entity other) {
        Vec3 chest = defender.position().add(0, defender.getBbHeight() * 0.72, 0);
        Vec3 toward = new Vec3(other.getX() - defender.getX(), 0, other.getZ() - defender.getZ());
        double distance = toward.length();
        double reach = Math.min(defender.getBbWidth() * 0.5 + 0.35, distance * 0.5);
        return distance < 1.0E-4 ? chest : chest.add(toward.scale(reach / distance));
    }

    /** After a critical or a repulsion lands. Whoever answers to blows sees to its own staggers. */
    public static void shake(LivingEntity target) {
        if (target instanceof Mob && !(target instanceof ReactsToBlows) && !target.getType().is(UNSHAKEN)) {
            Stagger.apply(target, GuardConfig.critical(WeaponKind.NORMAL).staggerTicks());
        }
    }

    /** Someone who fights the player: the streak counts only these, and only these are struck without being aimed at. */
    static boolean isRival(ServerPlayer player, LivingEntity e) {
        return e instanceof Enemy || e instanceof Player
                || e instanceof Mob mob && mob.getTarget() == player;
    }
}
