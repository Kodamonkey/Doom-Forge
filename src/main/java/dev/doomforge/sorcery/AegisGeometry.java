package dev.doomforge.sorcery;

import dev.doomforge.sorcery.core.Vec;
import javax.annotation.Nullable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Where a hit comes from, as the aegis sees it. Common code, shared by the damage block and the deflection. */
public final class AegisGeometry {
    private AegisGeometry() {
    }

    /**
     * Direction from the defender's bounding-box centre to {@code point}, or null when there is no
     * point or the result is not finite. A null direction means "no origin" to the aegis, which never
     * blocks it.
     *
     * <p>Measured between body centres on purpose: from the eyes to an attacker's feet, an adjacent
     * melee attacker falls more than 60 degrees below a level look, outside the 120-degree cone.
     */
    /**
     * The point a damage source comes from, as the aegis measures it: the direct entity's
     * bounding-box centre when that is a projectile, otherwise the causing entity's bounding-box
     * centre, otherwise the source position (null when there is none).
     *
     * <p>The design defines the origin as the position of whoever causes the damage, or of the
     * projectile if it is one. Evoker fangs are not projectiles: their direct entity is the fang
     * under the player's feet, so the evoker that sent them is the origin. In melee the direct
     * entity is the attacker itself, so nothing changes there.
     */
    @Nullable
    public static Vec3 damageOrigin(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile) {
            return direct.getBoundingBox().getCenter();
        }
        Entity causing = source.getEntity();
        if (causing != null) {
            return causing.getBoundingBox().getCenter();
        }
        return source.getSourcePosition();
    }

    @Nullable
    public static Vec fromBodyCentre(LivingEntity defender, @Nullable Vec3 point) {
        if (point == null) {
            return null;
        }
        Vec3 centre = defender.getBoundingBox().getCenter();
        Vec direction = new Vec(point.x - centre.x, point.y - centre.y, point.z - centre.z);
        return direction.isFinite() ? direction : null;
    }
}
