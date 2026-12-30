package dev.doomforge.sorcery;

import com.google.common.collect.MapMaker;
import dev.doomforge.combat.core.Defense;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.folk.FolkBody;
import dev.doomforge.saga.Doing;
import dev.doomforge.sorcery.core.Box;
import dev.doomforge.sorcery.core.FarnessRules;
import dev.doomforge.sorcery.core.Vec;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Farness acting on whatever moves near its holder. Common code: both sides run it on projectiles, so
 * each client sees them brake by itself, smoothly, and the server only corrects. Mobs belong to the
 * server; a player's movement belongs to that player's own client.
 *
 * <p>Everything is recomputed on every tick from what was moving, and nothing is written on the entity
 * that would outlive the barrier: one saved half way simply falls when it is loaded.
 */
public final class FarnessField {
    /** A longer move than this in one tick is a teleport, and does not cross the space in between. */
    private static final double TELEPORT = 8;
    /** Blocks per tick at which a held projectile is carried along when its holder walks into it. */
    private static final double CARRY = 0.3;
    /** Speed a hanging projectile claims to have between ticks: only its direction matters. */
    private static final double CLAIMED_SPEED = 0.02;
    /** From this slope on, something hanging overhead would fall on the holder. */
    private static final double OVERHEAD = 0.7;
    private static final double SLIDE_OFF = 0.14;
    /** What flies without gravity does not fall by itself: it is sent down. */
    private static final Vec3 FALL = new Vec3(0, -0.1, 0);

    /** Holders of each side. By identity: two player objects with the same id are equal to Minecraft. */
    private static final Set<Player> SERVER = holders();
    private static final Set<Player> CLIENT = holders();

    private FarnessField() {
    }

    private static Set<Player> holders() {
        return Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    }

    /** Known by every client that sees the player. */
    public static boolean isUp(Player player) {
        return Boolean.TRUE.equals(player.getExistingDataOrNull(SorceryAttachments.FARNESS));
    }

    /** Call every tick for every player, so that the rest costs nothing while nobody holds Farness. */
    static void watch(Player player) {
        Set<Player> holders = holders(player.level());
        if (isUp(player)) {
            holders.add(player);
        } else {
            holders.remove(player);
        }
    }

    private static Set<Player> holders(Level level) {
        return level.isClientSide() ? CLIENT : SERVER;
    }

    /** The players of this level who hold Farness now. */
    public static List<Player> in(Level level) {
        Set<Player> holders = holders(level);
        if (holders.isEmpty()) {
            return List.of();
        }
        return holders.stream().filter(p -> p.level() == level && !p.isRemoved() && p.isAlive() && isUp(p)).toList();
    }

    /** Neighbours, allies, own pets and whatever rides along with the holder pass freely; so do their projectiles. */
    public static boolean stops(Player holder, Entity comer) {
        Entity who = comer instanceof Projectile projectile ? projectile.getOwner() : comer;
        if (who == null) {
            return true;
        }
        if (who == holder || who.isSpectator() || FolkBody.passes(who) || holder.isAlliedTo(who)
                || who.getRootVehicle() == holder.getRootVehicle()) {
            return false;
        }
        return !(who instanceof OwnableEntity pet && holder.getUUID().equals(pet.getOwnerUUID()));
    }

    /** The holder's body with room for {@code comer}: distances to it are measured from the comer's centre. */
    private static Box roomFor(Entity comer, Player holder) {
        AABB body = holder.getBoundingBox();
        AABB box = comer.getBoundingBox();
        return new Box(new Vec(body.minX, body.minY, body.minZ), new Vec(body.maxX, body.maxY, body.maxZ))
                .grow(box.getXsize() / 2, box.getYsize() / 2, box.getZsize() / 2);
    }

    /** Free blocks between two bodies. */
    public static double gap(Entity comer, Player holder) {
        return roomFor(comer, holder).distance(vec(comer.getBoundingBox().getCenter()));
    }

    /** True while this projectile brakes or hangs in somebody's Farness. */
    public static boolean isHeld(Projectile projectile) {
        return projectile.hasData(SorceryAttachments.HELD_FLIGHT);
    }

    public static double radius() {
        return ServerConfig.sorcery().farness().radius();
    }

    /** Just before the projectile moves: how far it gets this tick. */
    public static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Projectile projectile)) {
            return;
        }
        List<Player> holders = in(projectile.level());
        HeldFlight held = projectile.getExistingDataOrNull(SorceryAttachments.HELD_FLIGHT);
        if (holders.isEmpty() && held == null) {
            return;
        }
        // An arrow stuck in a block, or a trident flying back to its owner.
        if (projectile instanceof AbstractArrow arrow && (arrow.inGround || arrow.isNoPhysics())) {
            if (held != null) {
                projectile.removeData(SorceryAttachments.HELD_FLIGHT);
            }
            return;
        }
        Vec motion = held != null ? held.motion() : vec(projectile.getDeltaMovement());
        Vec at = vec(projectile.getBoundingBox().getCenter());
        Vec least = motion;
        Player by = null;
        for (Player holder : holders) {
            if (stops(holder, projectile)) {
                Vec step = FarnessRules.hang(at, motion, roomFor(projectile, holder), radius());
                if (step.length() < least.length() * 0.999) {
                    least = step;
                    by = holder;
                }
            }
        }
        if (by != null) {
            if (held == null) {
                Doing.stops(by, Defense.FARNESS, projectile.getOwner());
            }
            projectile.setData(SorceryAttachments.HELD_FLIGHT, new HeldFlight(motion, by));
            projectile.setDeltaMovement(vec3(least));
            carryAlong(projectile, by, motion);
        } else if (held != null) {
            letGo(projectile, held, holders.contains(held.holder()));
            if (projectile.isRemoved()) {
                event.setCanceled(true); // or it would still take its last step
            }
        }
    }

    /** Whoever walks towards something that hangs in the air takes it along: it does not get closer that way either. */
    private static void carryAlong(Projectile projectile, Player holder, Vec motion) {
        Box room = roomFor(projectile, holder);
        Vec at = vec(projectile.getBoundingBox().getCenter());
        double missing = FarnessRules.hold(radius()) - room.distance(at);
        if (missing > 0.01) {
            Vec out = room.outwards(at);
            Vec away = out.equals(Vec.ZERO) ? motion.normalized().scale(-1) : out;
            projectile.setPos(projectile.position().add(vec3(away.scale(Math.min(missing, CARRY)))));
        }
    }

    /** Still up, it only got out of the way and flies on; else it has lost all its speed and falls. */
    private static void letGo(Projectile projectile, HeldFlight held, boolean stillUp) {
        projectile.removeData(SorceryAttachments.HELD_FLIGHT);
        Vec3 onwards = vec3(held.motion());
        if (!stillUp) {
            double left = FarnessRules.slowdown(gap(projectile, held.holder()), radius());
            onwards = onwards.scale(left);
            if (left < 0.5 && projectile instanceof PiercingShot shot) {
                // Too wide to fall without catching the holder.
                shot.stop();
                return;
            }
            if (left < 0.5 && projectile.getGravity() == 0) {
                onwards = FALL;
            }
            Vec3 above = projectile.position().subtract(held.holder().getEyePosition());
            if (above.y > OVERHEAD * above.length()) {
                // It would come down on the holder's head: let it slide off to a side.
                Vec3 side = new Vec3(above.x, 0, above.z);
                if (side.lengthSqr() < 1.0E-4) {
                    side = Vec3.directionFromRotation(0, held.holder().getYRot());
                }
                onwards = onwards.add(side.normalize().scale(SLIDE_OFF));
            }
        }
        projectile.setDeltaMovement(onwards);
        projectile.hasImpulse = true; // so that the server tells everybody now
    }

    public static void onEntityTickPost(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity instanceof Projectile projectile) {
            HeldFlight held = projectile.getExistingDataOrNull(SorceryAttachments.HELD_FLIGHT);
            if (held != null) {
                // Its own tick added gravity: keep the direction true for whoever starts watching it now.
                projectile.setDeltaMovement(vec3(held.motion().normalized().scale(CLAIMED_SPEED)));
            }
        } else if (entity instanceof Mob mob && !mob.level().isClientSide() && !mob.isNoAi() && !mob.isPassenger()) {
            holdOff(mob);
        }
    }

    /** Takes back the part of this tick's movement that Farness does not let through. */
    public static void holdOff(Entity walker) {
        List<Player> holders = in(walker.level());
        if (holders.isEmpty()) {
            return;
        }
        Vec3 from = new Vec3(walker.xo, walker.yo, walker.zo);
        Vec3 wanted = walker.position().subtract(from);
        if (wanted.lengthSqr() < 1.0E-8 || wanted.lengthSqr() > TELEPORT * TELEPORT) {
            return;
        }
        for (Player holder : holders) {
            if (!stops(holder, walker)) {
                continue;
            }
            Box room = roomFor(walker, holder);
            Vec start = vec(walker.getBoundingBox().getCenter().subtract(wanted));
            Vec3 got = vec3(FarnessRules.holdOff(start, vec(wanted), room, radius()));
            Vec3 back = got.subtract(wanted);
            if (back.lengthSqr() < 1.0E-10) {
                continue;
            }
            if (!fits(walker, back)) {
                // Below or above the holder, part of it points into the ground.
                back = back.multiply(1, 0, 1);
                got = fits(walker, back) ? wanted.add(back) : Vec3.ZERO;
            }
            wanted = got;
            walker.setPos(from.add(wanted));
            // Its momentum goes too, or a falling body would keep gathering speed above the holder.
            Vec speed = vec(walker.getDeltaMovement());
            Vec out = room.outwards(vec(walker.getBoundingBox().getCenter()));
            double approach = -speed.dot(out);
            if (approach > 0) {
                double lost = 1 - FarnessRules.slowdown(gap(walker, holder), radius());
                walker.setDeltaMovement(vec3(speed.plus(out.scale(approach * lost))));
            }
        }
    }

    private static boolean fits(Entity walker, Vec3 moved) {
        return walker.level().noCollision(walker, walker.getBoundingBox().move(moved));
    }

    /** The last defence: something that found its way to the body anyway stops there. Both sides, like the aegis. */
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof Player holder
                && isUp(holder) && stops(holder, event.getProjectile())) {
            event.setCanceled(true);
            Projectile projectile = event.getProjectile();
            HeldFlight held = projectile.getExistingDataOrNull(SorceryAttachments.HELD_FLIGHT);
            Vec motion = held != null ? held.motion() : vec(projectile.getDeltaMovement());
            projectile.setData(SorceryAttachments.HELD_FLIGHT, new HeldFlight(motion, holder));
            projectile.setDeltaMovement(vec3(motion.normalized().scale(1.0E-3)));
        }
    }

    /** What a projectile was doing when Farness caught it. Never saved nor sent: see the class comment. */
    public record HeldFlight(Vec motion, Player holder) {
        static final HeldFlight NONE = new HeldFlight(Vec.ZERO, null);
    }

    private static Vec vec(Vec3 v) {
        return new Vec(v.x, v.y, v.z);
    }

    private static Vec3 vec3(Vec v) {
        return new Vec3(v.x(), v.y(), v.z());
    }
}
