package dev.doomforge.combat;

import dev.doomforge.combat.core.SilentStrike;
import dev.doomforge.combat.core.SilentStrike.Edge;
import dev.doomforge.combat.core.SilentStrike.Outcome;
import dev.doomforge.combat.core.SilentStrike.Place;
import dev.doomforge.combat.core.SilentStrike.Way;
import dev.doomforge.combat.core.SilentTrail;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.config.StealthConfig;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.Opponents;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.mobility.LowBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.Ledge;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import dev.doomforge.stamina.Stamina;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The strike on whoever has not found the player out: what it needs from the world. The same on both sides. */
public final class Silence {
    public static final int NOBODY = -1;
    /** Full width of where somebody is taken from above or from an edge, in degrees. */
    private static final double WIDE = 140;
    /** From the eyes, further than anybody taken without flying. */
    private static final double NEAR = 7;
    private static final double FAR = 11;
    /** Somebody else in front of the blade comes first. */
    private static final double IN_THE_WAY = 3;
    /** Heights of the body that need a free way through the air. */
    private static final double[] BODY = {0.3, 1.5};

    private Silence() {
    }

    /** Whether it is theirs, and works here. */
    public static boolean works(Player player) {
        return ServerConfig.newCore() && StealthConfig.world() == Stealth.ALL && ServerConfig.combat().enabled()
                && Gifts.has(player, Gift.SILENT_STRIKE) && CombatWeapons.isComboWeapon(player.getMainHandItem());
    }

    /**
     * How this one is taken, or null if they are not.
     *
     * @param spent see {@link SilentStrike#outcome}
     * @param trail whether {@link SilentTrail#open}
     * @param slack blocks
     */
    @Nullable
    public static Way way(Player player, CombatData data, LivingEntity foe, boolean spent, boolean trail, double slack, long now) {
        if (!(foe instanceof Mob mob) || !mob.isAlive() || !Alertness.obeys(mob) || StrikeTargets.isFriend(player, mob)) {
            return null;
        }
        Way way = SilentStrike.way(new Place(away(player, foe), foe.getY() - player.getY(), falling(player), edge(player, data, foe, now),
                trail && pays(player)), slack);
        return way == null || SilentStrike.outcome(Opponents.rank(mob), spent, way) == Outcome.NOTHING
                || way.flies() && !clearWay(player, foe) ? null : way;
    }

    /** Whether it kills them. */
    public static boolean kills(LivingEntity foe) {
        return foe instanceof Mob mob && SilentStrike.outcome(Opponents.rank(mob), false, Way.BEHIND) == Outcome.KILLS;
    }

    /** From the click to the contact. */
    public static int ticks(Player player, LivingEntity foe, Way way) {
        return way == Way.TRAIL ? SilentTrail.ticks(Math.hypot(away(player, foe), foe.getY() - player.getY())) : 0;
    }

    /** Where the body of the player ends up, going for somebody, is up to whoever moves them; this is how near they have to be. */
    public static boolean reaches(Player player, LivingEntity foe, double slack) {
        return Math.sqrt(player.getBoundingBox().distanceToSqr(foe.getBoundingBox().getCenter())) <= SilentStrike.REACH + slack;
    }

    /**
     * On the player's own side: whom a click takes, or null. Somebody else who stands closer to where they look comes first.
     *
     * @param unaware whether this one has not found them out
     * @param trail   whether {@link SilentTrail#open}
     */
    @Nullable
    public static LivingEntity aimed(Player player, CombatData data, Predicate<LivingEntity> rival, Predicate<LivingEntity> unaware,
            boolean trail, long now) {
        boolean wide = data.feet.stance(now) == Stance.LEDGE || falling(player) > 0;
        LivingEntity near = first(player, NEAR, wide ? WIDE : SilentStrike.ARC, rival,
                e -> unaware.test(e) && way(player, data, e, false, false, 0, now) != null);
        return near != null || !trail ? near : first(player, FAR, SilentTrail.ARC, rival,
                e -> unaware.test(e) && way(player, data, e, false, true, 0, now) != null);
    }

    @Nullable
    private static LivingEntity first(Player player, double reach, double arc, Predicate<LivingEntity> rival, Predicate<LivingEntity> taken) {
        List<LivingEntity> found = StrikeTargets.find(player, reach, arc, rival,
                e -> taken.test(e) || Math.sqrt(e.getBoundingBox().distanceToSqr(LowBody.strikesFrom(player))) < IN_THE_WAY);
        return found.isEmpty() || !taken.test(found.getFirst()) ? null : found.getFirst();
    }

    /** Only in a fight. */
    public static float cost(Player player, Way way) {
        return way == Way.TRAIL && player.getData(MobilityAttachments.FOUGHT) ? SilentTrail.COST : 0;
    }

    private static boolean pays(Player player) {
        return Stamina.state(player).covers(cost(player, Way.TRAIL));
    }

    private static double falling(Player player) {
        return player.onGround() || player.getAbilities().flying ? 0 : player.fallDistance;
    }

    /** From the middle of the player to the body, along the floor. */
    private static double away(Player player, LivingEntity foe) {
        return away(foe.getBoundingBox(), player.getX(), player.getZ());
    }

    private static double away(AABB body, double x, double z) {
        return Math.hypot(x - Mth.clamp(x, body.minX, body.maxX), z - Mth.clamp(z, body.minZ, body.maxZ));
    }

    @Nullable
    private static Edge edge(Player player, CombatData data, LivingEntity foe, long now) {
        Ledge ledge = data.feet.stance(now) == Stance.LEDGE ? MobilityAttachments.state(player).grip().held() : null;
        return ledge == null ? null : new Edge(away(foe.getBoundingBox(), ledge.wall().nx() != 0 ? ledge.face() : player.getX(),
                ledge.wall().nz() != 0 ? ledge.face() : player.getZ()), foe.getY() - ledge.top());
    }

    /** Round the edge that is between them: up first, or down last. */
    private static boolean clearWay(Player player, LivingEntity foe) {
        Vec3 from = player.position();
        Vec3 to = foe.position();
        Vec3 corner = to.y > from.y ? new Vec3(from.x, to.y, from.z) : new Vec3(to.x, from.y, to.z);
        for (double up : BODY) {
            if (!StrikeTargets.clear(player, from.add(0, up, 0), corner.add(0, up, 0))
                    || !StrikeTargets.clear(player, corner.add(0, up, 0), to.add(0, up, 0))) {
                return false;
            }
        }
        return true;
    }
}
