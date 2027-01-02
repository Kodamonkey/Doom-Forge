package dev.doomforge.combat;

import dev.doomforge.combat.core.ComboFlag;
import dev.doomforge.combat.core.Move;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.combat.core.twinblades.CounterStep;
import dev.doomforge.combat.core.twinblades.Form;
import dev.doomforge.combat.core.twinblades.FormChoice;
import dev.doomforge.combat.core.twinblades.FormRules;
import dev.doomforge.combat.core.twinblades.FormRun;
import dev.doomforge.combat.core.twinblades.FormSpec;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.LowBody;
import dev.doomforge.progress.Abilities;
import dev.doomforge.progress.core.Ability;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.twinblades.TwinBladesClips;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.DoubleStream;
import javax.annotation.Nullable;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What the forms of the twin blades branch need from the world. The same on both sides. */
public final class Forms {
    /** How far the enemy of the farthest form that needs one is looked for, and the width of the look in degrees. */
    private static final double LOOKS = 4;
    private static final double WIDTH = 90;
    /** How much further than anybody the one that the player has just gone through may be. */
    private static final double THROUGH = 1.5;
    /** Where the middle of the body goes, above the feet. */
    private static final double CHEST = 1.0;
    private static final double STEP_DOWN = 1.01;

    private Forms() {
    }

    /** {@link FormRules#stops}. */
    public static boolean stops(Set<ComboFlag> flags) {
        return FormRules.stops(flags, ServerConfig.combatEnabled());
    }

    /** {@link FormRules#landsFirst}. */
    public static boolean landsFirst(FormRun form, Set<ComboFlag> flags, long now) {
        return FormRules.landsFirst(form, flags, ServerConfig.combatEnabled(), now);
    }

    /** Empty for whoever has learnt none, and then nothing here is ever asked again. */
    public static Set<Form> known(Player player) {
        return Form.known(ability -> Abilities.has(player, ability));
    }

    /**
     * A photo of the player for {@link FormChoice}.
     *
     * @param covered the guard button is down and nothing keeps the guard from answering
     * @param foeAt   {@link #firstAt} for whoever plays, {@link #nearestAt} for whoever judges it
     */
    public static FormChoice.Facts facts(Player player, CombatData data, Set<Form> known, boolean covered, boolean streakFull,
            float stamina, double foeAt, long now) {
        FormChoice.Facts facts = new FormChoice.Facts();
        facts.light = CombatWeapons.kind(player.getMainHandItem()) == WeaponKind.LIGHT;
        facts.covered = covered;
        facts.known = known;
        facts.streakFull = streakFull;
        facts.stamina = stamina;
        facts.foeAt = foeAt;
        facts.sinceDefence = (int) Math.clamp(now - data.defendedAt, 0, FormChoice.NEVER);
        LivingEntity by = living(player.level(), data.defendedBy);
        if (by != null && StrikeTargets.canStrike(player, by) && player.hasLineOfSight(by)) {
            facts.defendedAt = away(player, by);
        }
        return facts;
    }

    /** How far the enemy that a strike would reach first is, or infinity. */
    public static double firstAt(Player player, Predicate<LivingEntity> rival) {
        LivingEntity first = first(player, LOOKS, rival);
        return first == null ? Double.POSITIVE_INFINITY : away(player, first);
    }

    /**
     * The same for the server, which does not know whom the player saw first: somebody just out of their reach may be
     * within this one and closer to the crosshair. The nearest of all those it may have been.
     *
     * @param slack blocks more that an enemy may be away and still be seen
     */
    public static double nearestAt(Player player, double slack, Predicate<LivingEntity> rival) {
        return DoubleStream.of(LOOKS, LOOKS + slack).flatMap(reach -> StrikeTargets.find(player, reach, WIDTH, rival).stream()
                .mapToDouble(e -> away(player, e))).min().orElse(Double.POSITIVE_INFINITY);
    }

    /**
     * Somebody who fights, for all that the client can tell: it does not know against whom. The server takes it for true
     * when it judges which form came out, and nobody is hurt for it.
     */
    public static boolean looksLikeRival(LivingEntity e) {
        return e instanceof Enemy || e instanceof Player other && !other.isSpectator() || e instanceof Mob mob && mob.isAggressive();
    }

    /** Whom a strike of this reach would reach first, or null. */
    @Nullable
    public static LivingEntity first(Player player, double reach, Predicate<LivingEntity> rival) {
        List<LivingEntity> found = StrikeTargets.find(player, reach, WIDTH, rival);
        return found.isEmpty() ? null : found.getFirst();
    }

    /** From the eyes to the body, like the reach of any strike. */
    public static double away(Player player, LivingEntity one) {
        return Math.sqrt(one.getBoundingBox().distanceToSqr(LowBody.strikesFrom(player)));
    }

    /** Alive, or null. */
    @Nullable
    public static LivingEntity living(Level level, int id) {
        return id >= 0 && level.getEntity(id) instanceof LivingEntity one && one.isAlive() ? one : null;
    }

    /**
     * Whoever a cut of this form reaches now, the principal first.
     *
     * @param foe whom it is for, wherever the player looks, or null for whoever is in front
     */
    public static List<LivingEntity> reached(Player player, FormSpec spec, @Nullable LivingEntity foe, Predicate<LivingEntity> rival) {
        double reach = StrikeTargets.reach(player, spec.reach());
        List<LivingEntity> found = StrikeTargets.find(player, reach, spec.arc(), rival);
        if (foe != null && StrikeTargets.canStrike(player, foe) && away(player, foe) <= reach + THROUGH && player.hasLineOfSight(foe)) {
            found.remove(foe);
            found.addFirst(foe);
        }
        return found;
    }

    /** Where the counter leaves the player, who began it at {@code from}. */
    public static CounterStep.Landing landing(Player player, Vec3 from, LivingEntity foe) {
        Level level = player.level();
        return CounterStep.land(vec(from), vec(foe.position()), player.getBbWidth() / 2, foe.getBbWidth() / 2, new CounterStep.Room() {
            @Override
            public boolean fits(Vec feet) {
                AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(feet.x(), feet.y(), feet.z());
                AABB under = body.expandTowards(0, -STEP_DOWN, 0);
                return level.noCollision(player, body.deflate(1.0E-4)) && !level.noCollision(player, under)
                        && level.getBlockStates(under).noneMatch(s -> s.getFluidState().is(FluidTags.LAVA) || s.is(BlockTags.FIRE));
            }

            @Override
            public boolean clear(Vec a, Vec b) {
                return StrikeTargets.clear(player, chest(a), chest(b));
            }
        });
    }

    private static Vec3 chest(Vec feet) {
        return new Vec3(feet.x(), feet.y() + CHEST, feet.z());
    }

    private static Vec vec(Vec3 v) {
        return new Vec(v.x, v.y, v.z);
    }

    /** Whether the other blade cuts too: with this weapon, for this player. */
    public static boolean doubled(Player player, CombatData data, Move move) {
        return move == Move.CHAIN && data.seenKind == WeaponKind.LIGHT && Abilities.has(player, Ability.DOUBLE_EDGE);
    }

    /** The clip of a strike of the combo, with one blade or with both. */
    public static String strikeClip(Player player, CombatData data, Move move, int hit) {
        if (move == Move.SILENT && data.silent != null) {
            return CombatClips.silent(data.silent.way());
        }
        return doubled(player, data, move) ? TwinBladesClips.twin(hit)
                : ServerConfig.newCore() ? CombatClips.of(move, hit) : CombatClips.hit(hit);
    }

    public static String clip(Form form) {
        return switch (form) {
            case WIND_BLADE -> TwinBladesClips.WIND_BLADE;
            case STEEL_CROSS -> TwinBladesClips.STEEL_CROSS;
            case COUNTER_EDGE -> TwinBladesClips.BACK_EDGE;
            case EDGE_STORM -> TwinBladesClips.BLADE_STORM;
        };
    }
}
