package dev.doomforge.sorcery;

import dev.doomforge.combat.core.Defense;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.core.Deed;
import dev.doomforge.saga.Doing;
import dev.doomforge.sorcery.core.AegisRule;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.server.SpellEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * The aegis turning projectiles back. Common code: the impact event fires on both logical sides, and
 * both cancel it so the client does not predict a hit. Only the server discards or deflects the
 * projectile; the new motion reaches clients through the normal entity sync.
 */
public final class AegisDeflection {
    private AegisDeflection() {
    }

    /** Game bus, priority HIGH: other mods find the impact already cancelled. */
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Player player)) {
            return;
        }
        SorceryState state = SorceryAttachments.state(player);
        if (!state.aegisActive()) {
            return;
        }
        Projectile projectile = event.getProjectile();
        // Never bounce the defender's own projectiles, including one it has just turned back.
        // Fishing hooks and ender pearls are left to vanilla: their owner means more than kill credit
        // (who reels in, who teleports), so handing them to the defender would change their behaviour.
        if (ownedBy(projectile, player) || projectile instanceof FishingHook
                || projectile instanceof ThrownEnderpearl) {
            return;
        }
        Vec toProjectile = AegisGeometry.fromBodyCentre(player, projectile.getBoundingBox().getCenter());
        if (toProjectile == null
                || !AegisRule.inCone(state.aegisFacing(), toProjectile, ServerConfig.sorcery().aegisConeDegrees())) {
            return;
        }
        event.setCanceled(true);
        if (player.level().isClientSide()) {
            return;
        }
        Vec3 at = projectile.position();
        Entity thrower = projectile.getOwner();
        if (projectile instanceof LlamaSpit || projectile instanceof ShulkerBullet
                || projectile instanceof ThrownPotion) {
            // As the plan specifies: llama spit only damps its own velocity each tick and shulker
            // bullets home back in, so these two are removed instead of turned back. Thrown potions
            // too: the design lists witch potions as blocked, not returned, and a returned splash
            // owned by the defender would land close enough to hit them as self-inflicted damage.
            projectile.discard();
        } else {
            // Half speed straight back, and the projectile now belongs to the defender. Setting a
            // player owner makes a DISALLOWED arrow or trident pickupable (AbstractArrow.setOwner):
            // keep the original pickup rule so skeleton arrows and drowned tridents stay uncollectable.
            AbstractArrow arrow = projectile instanceof AbstractArrow a ? a : null;
            AbstractArrow.Pickup pickup = arrow != null ? arrow.pickup : null;
            double speed = projectile.getDeltaMovement().length();
            projectile.deflect(ProjectileDeflection.REVERSE, player, player, false);
            if (projectile instanceof ArcaneBolt && thrower instanceof Mob caster && caster.isAlive()) {
                projectile.setDeltaMovement(backTo(caster, at, speed));
            }
            if (arrow != null) {
                arrow.pickup = pickup;
            }
            if (player instanceof ServerPlayer defender) {
                Deeds.done(defender, Deed.BOLT_RETURNED);
            }
        }
        SpellEffects.aegisBlockSignal(player, at);
        Doing.stops(player, Defense.AEGIS, thrower);
    }

    /** The spell of a creature goes back as fast as it came, to where whoever cast it is going to be. */
    private static Vec3 backTo(Mob caster, Vec3 from, double speed) {
        Vec3 chest = caster.getBoundingBox().getCenter();
        Vec3 step = new Vec3(caster.getX() - caster.xo, 0, caster.getZ() - caster.zo);
        Vec3 ahead = chest.add(step.scale(chest.distanceTo(from) / Math.max(0.1, speed)));
        return ahead.subtract(from).normalize().scale(speed);
    }

    private static boolean ownedBy(Projectile projectile, Player player) {
        Entity owner = projectile.getOwner();
        return owner != null && owner.getUUID().equals(player.getUUID());
    }
}
