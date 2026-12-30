package dev.doomforge.combat;

import dev.doomforge.combat.core.ArcResult;
import dev.doomforge.combat.core.ArcRule;
import dev.doomforge.combat.core.ComboTuning;
import dev.doomforge.combat.core.MoveSpec;
import dev.doomforge.combat.core.TargetFacts;
import dev.doomforge.combat.server.ServerDelay;
import dev.doomforge.mobility.LowBody;
import dev.doomforge.sorcery.core.Vec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Who a strike reaches. The same on both sides: the client shows at once what the server will decide. */
public final class StrikeTargets {
    /** How far a player reaches in Minecraft: the reach of a strike goes up and down with it. */
    private static final double USUAL_REACH = 3;
    /** For each tick that an enemy's blow would wait for this player, blocks and degrees. */
    private static final double REACH_PER_TICK = 0.15;
    private static final double ARC_PER_TICK = 5;

    private StrikeTargets() {
    }

    /**
     * Whoever the strike with these numbers reaches now: the principal first, then the secondaries.
     *
     * @param taller blocks above and below somebody that also count as them
     */
    public static List<LivingEntity> reached(Player player, MoveSpec spec, double taller, ComboTuning tuning,
            Predicate<LivingEntity> rival) {
        double reach = spec.reach() > 0 ? reach(player, spec.reach()) : player.entityInteractionRange() + tuning.reachBonus();
        double arc = spec.arc() > 0 ? spec.arc() : tuning.arcDegrees();
        List<LivingEntity> out = find(player, reach, arc, taller, rival, e -> true);
        int late = player instanceof ServerPlayer far ? ServerDelay.ticks(far) : 0;
        if (late > 0) {
            // They see their enemies where they were. Not other players, who would be struck from too far away. And
            // whoever is behind the one they have struck is not aimed at.
            boolean struck = !out.isEmpty();
            find(player, reach + late * REACH_PER_TICK, arc + late * ARC_PER_TICK, taller, rival,
                    e -> !(e instanceof Player) && !out.contains(e) && (!struck || !isFriend(player, e) && rival.test(e))).forEach(out::add);
        }
        return out;
    }

    /** What a strike that says it reaches this far reaches in the hands of this player. */
    public static double reach(Player player, double told) {
        return player.entityInteractionRange() + told - USUAL_REACH;
    }

    /**
     * @param arc   full width, in degrees
     * @param rival whether this one fights the player: only these may be struck without being aimed at
     */
    public static List<LivingEntity> find(Player player, double reach, double arc, Predicate<LivingEntity> rival) {
        return find(player, reach, arc, 0, rival, e -> true);
    }

    /** @param counts whoever does not is as if they were not there */
    static List<LivingEntity> find(Player player, double reach, double arc, Predicate<LivingEntity> rival,
            Predicate<LivingEntity> counts) {
        return find(player, reach, arc, 0, rival, counts);
    }

    private static List<LivingEntity> find(Player player, double reach, double arc, double taller,
            Predicate<LivingEntity> rival, Predicate<LivingEntity> counts) {
        Vec3 eye = LowBody.strikesFrom(player);
        Vec3 look = player.getLookAngle();
        Map<Integer, LivingEntity> byId = new HashMap<>();
        List<TargetFacts> facts = new ArrayList<>();
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach + 1),
                e -> canStrike(player, e) && counts.test(e))) {
            AABB box = e.getBoundingBox().inflate(0, taller, 0);
            Vec3 aim = aimPoint(box, eye, look, reach);
            boolean visible = player.hasLineOfSight(e)
                    || clear(player, eye, taller == 0 ? aim : aimPoint(e.getBoundingBox(), eye, look, reach));
            byId.put(e.getId(), e);
            facts.add(new TargetFacts(e.getId(), vec(aim.subtract(eye)), Math.sqrt(box.distanceToSqr(eye)), visible,
                    !isFriend(player, e) && rival.test(e)));
        }
        ArcResult result = ArcRule.select(vec(look), reach, facts, arc);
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
    public static boolean canStrike(Player player, LivingEntity e) {
        return e != player && e.isAlive() && e.isAttackable() && e.isPickable() && !e.isSpectator() && e != player.getVehicle()
                && !(e instanceof ArmorStand) && !(e instanceof Player other && !player.canHarmPlayer(other));
    }

    /** Whoever a blow that is not aimed must never hurt: allies, own pets and villagers. */
    public static boolean isFriend(Player player, LivingEntity e) {
        return player.isAlliedTo(e) || e instanceof AbstractVillager
                || e instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID());
    }

    /** No block between the two points. Covers a target whose eyes are hidden but whose body is not. */
    public static boolean clear(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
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

    private static Vec vec(Vec3 v) {
        return new Vec(v.x, v.y, v.z);
    }
}
