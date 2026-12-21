package dev.doomforge.sorcery;

import dev.doomforge.config.ServerConfig;
import dev.doomforge.sorcery.core.AegisRule;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.server.SpellEffects;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.ShulkerBullet;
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

    /** Game bus, priority HIGH: runs before Epic Fight's own impact listener (NORMAL). */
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
        if (ownedBy(projectile, player)) {
            return;
        }
        Vec toProjectile = fromBodyCentre(player, projectile.getBoundingBox().getCenter());
        if (toProjectile == null
                || !AegisRule.inCone(state.aegisFacing(), toProjectile, ServerConfig.sorcery().aegisConeDegrees())) {
            return;
        }
        event.setCanceled(true);
        if (player.level().isClientSide()) {
            return;
        }
        Vec3 at = projectile.position();
        if (projectile instanceof LlamaSpit || projectile instanceof ShulkerBullet) {
            // Llama spit overwrites any new velocity and shulker bullets home back in: just remove them.
            projectile.discard();
        } else {
            // Half speed straight back, and the projectile now belongs to the defender.
            projectile.deflect(ProjectileDeflection.REVERSE, player, player, false);
        }
        SpellEffects.aegisBlockSignal(player, at);
    }

    /**
     * Direction from the defender's bounding-box centre to {@code point}, or null when there is no
     * point or the result is not finite. A null direction means "no origin" to the aegis, which never
     * blocks it. Shared by the damage block and the deflection.
     *
     * <p>Measured between body centres on purpose: from the eyes to an attacker's feet, an adjacent
     * melee attacker falls more than 60 degrees below a level look, outside the 120-degree cone.
     */
    @Nullable
    public static Vec fromBodyCentre(LivingEntity defender, @Nullable Vec3 point) {
        if (point == null) {
            return null;
        }
        Vec3 centre = defender.getBoundingBox().getCenter();
        Vec direction = new Vec(point.x - centre.x, point.y - centre.y, point.z - centre.z);
        return direction.isFinite() ? direction : null;
    }

    private static boolean ownedBy(Projectile projectile, Player player) {
        Entity owner = projectile.getOwner();
        return owner != null && owner.getUUID().equals(player.getUUID());
    }
}
