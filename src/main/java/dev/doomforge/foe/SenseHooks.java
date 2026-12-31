package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import dev.doomforge.config.StealthConfig;
import dev.doomforge.foe.core.Awareness;
import dev.doomforge.foe.core.Noise;
import dev.doomforge.foe.core.Stealth;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.murk.HeldBreath;
import dev.doomforge.sorcery.ArcaneBolt;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Ties {@link Alertness} to the monsters of Minecraft and to what players do. A monster goes on choosing its target by
 * itself; it only does not count a player it has not found out. Nothing is cancelled: that would take its prey from a
 * zombie that chases a villager.
 */
public final class SenseHooks {
    /** {@code data/doomforge/tags/block/soft_landing.json}. */
    private static final TagKey<Block> SOFT = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "soft_landing"));
    private static final ResourceLocation QUICK_CROUCH = ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "quick_crouch");
    /** On top of the 0.3 of Minecraft. */
    private static final double CROUCHES_FASTER = 0.45;
    /** After attacking, before strolling. */
    private static final int PRIORITY = 3;

    private SenseHooks() {
    }

    static void onServerTick(ServerTickEvent.Pre event) {
        Alertness.lookInTurn();
    }

    static void onServerStopped(ServerStoppedEvent event) {
        Alertness.nobodyWaits();
    }

    static void onTickPre(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) {
            return;
        }
        if (!Alertness.obeys(mob)) {
            Alertness known = Alertness.existing(mob);
            if (known != null) {
                known.clear();
            }
            return;
        }
        Alertness.of(mob).tick();
    }

    /** The first time it needs senses. Without them its goals are as they were. */
    static void open(Mob mob, Alertness alertness) {
        for (WrappedGoal each : mob.targetSelector.getAvailableGoals()) {
            if (each.getGoal() instanceof NearestAttackableTargetGoal<?> goal
                    && (goal.targetType == Player.class || goal.targetType == ServerPlayer.class)) {
                Predicate<LivingEntity> own = filter(goal.targetConditions, mob, Awareness.State.FIGHT);
                alertness.wants(own);
            }
        }
        int priority = PRIORITY;
        for (WrappedGoal each : mob.goalSelector.getAvailableGoals()) {
            if (each.getGoal() instanceof LookAtPlayerGoal goal && goal.lookAtType == Player.class) {
                filter(goal.lookAtContext, mob, Awareness.State.DOUBT);
            } else if (each.getGoal() instanceof RandomStrollGoal) {
                priority = Math.clamp(each.getPriority() - 1, 0, priority);
            }
        }
        mob.goalSelector.addGoal(priority, new SenseGoal(mob, alertness));
    }

    /**
     * A player does not count until it is at least this aware of them.
     *
     * @return what it asked of them before
     */
    private static Predicate<LivingEntity> filter(TargetingConditions conditions, Mob mob, Awareness.State from) {
        Predicate<LivingEntity> before = conditions.selector == null ? who -> true : conditions.selector;
        conditions.selector(who -> (!(who instanceof ServerPlayer player) || !Alertness.obeys(mob)
                || (from == Awareness.State.FIGHT ? Alertness.state(mob, player) == from
                        : Alertness.state(mob, player) != Awareness.State.CALM)) && before.test(who));
        return before;
    }

    /** Whoever is hurt and lives knows by whom. */
    static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof Mob mob && mob.isAlive() && event.getSource().getEntity() instanceof ServerPlayer player
                && mob.canAttack(player)) {
            Alertness.reveal(mob, player);
        }
    }

    static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Mob mob && event.getEntity() instanceof ServerPlayer player
                && Alertness.existing(mob) instanceof Alertness known) {
            known.untold(player);
        }
    }

    static void onPlayerTick(PlayerTickEvent.Post event) {
        // Asked of all of them together: asking for this one would make it, and it would be saved with the player.
        if (event.getEntity() instanceof ServerPlayer player
                && player.getAttributes().hasModifier(Attributes.SNEAKING_SPEED, QUICK_CROUCH) != (StealthConfig.world() != Stealth.OFF)
                && player.getAttribute(Attributes.SNEAKING_SPEED) instanceof AttributeInstance speed) {
            if (speed.hasModifier(QUICK_CROUCH)) {
                speed.removeModifier(QUICK_CROUCH);
            } else {
                speed.addTransientModifier(new AttributeModifier(QUICK_CROUCH, CROUCHES_FASTER, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    // What is heard.

    /** This player has done this with their feet. */
    public static void moved(ServerPlayer player, MobilityMove move) {
        if (move == MobilityMove.DASH || move == MobilityMove.WALL_JUMP || move == MobilityMove.LEDGE_JUMP) {
            Exposure.of(player).moves();
        }
        Noise noise = switch (move) {
            case DOUBLE_JUMP, WALL_JUMP, LEDGE_JUMP -> Noise.AIR_JUMP;
            case CLIMB_UP -> Noise.CLIMB;
            case DASH -> player.isCrouching() ? Noise.LOW_MOVE : Noise.DASH;
            case ROLL, SLIDE, VAULT -> Noise.LOW_MOVE;
            case GLIDE, PLUNGE, LEDGE -> null;
        };
        if (noise != null && !hushed(player, noise)) {
            noise(player, noise);
        }
    }

    private static boolean hushed(ServerPlayer player, Noise noise) {
        return HeldBreath.holds(player) && noise.hushed(player.fallDistance);
    }

    /** This player makes this noise where they are. */
    public static void noise(ServerPlayer player, Noise noise) {
        Alertness.heard(player, player.position().add(0, 0.5, 0), noise);
    }

    static void onGameEvent(VanillaGameEvent event) {
        if (StealthConfig.world() == Stealth.OFF || !(author(event.getCause()) instanceof ServerPlayer player)
                || event.getLevel() != player.level()) { // What they left burning in another world.
            return;
        }
        Noise noise = noise(event, player);
        if (noise != null && !(event.getCause() == player && hushed(player, noise))) {
            Vec3 at = event.getEventPosition();
            Alertness.heard(player, event.getCause() == player && at.equals(player.position()) ? at.add(0, 0.5, 0) : at, noise);
        }
    }

    /** Of what a player throws or lights, that player. */
    @Nullable
    private static Entity author(@Nullable Entity cause) {
        return cause instanceof TraceableEntity thing ? thing.getOwner() : cause;
    }

    @Nullable
    private static Noise noise(VanillaGameEvent event, ServerPlayer player) {
        Holder<GameEvent> what = event.getVanillaEvent();
        if (what.is(GameEvent.STEP)) {
            // Minecraft gives one of these now and then for whoever crouches: moved by their client, they do not touch the ground.
            // And for whoever slides or rolls, which has made its own noise.
            Stance stance = MobilityAttachments.stance(player);
            boolean low = player.isCrouching() || stance == Stance.SLIDE || stance == Stance.ROLL;
            return event.getCause() != player || low ? null : player.isSprinting() ? Noise.RUN : Noise.WALK;
        }
        if (what.is(GameEvent.HIT_GROUND)) {
            return event.getCause() != player ? null : Noise.landing(player.fallDistance,
                    event.getContext().affectedState() != null && event.getContext().affectedState().is(SOFT), player.isCrouching());
        }
        if (what.is(GameEvent.PROJECTILE_LAND)) {
            return event.getCause() instanceof ArcaneBolt ? Noise.BOLT : Noise.ARROW;
        }
        for (Loud loud : LOUD) {
            if (loud.events.stream().anyMatch(what::is)) {
                return loud.noise;
            }
        }
        return null;
    }

    private record Loud(Noise noise, List<Holder.Reference<GameEvent>> events) {}

    private static final List<Loud> LOUD = List.of(
            new Loud(Noise.LID, List.of(GameEvent.BLOCK_OPEN, GameEvent.BLOCK_CLOSE, GameEvent.CONTAINER_OPEN, GameEvent.CONTAINER_CLOSE)),
            new Loud(Noise.BREAK, List.of(GameEvent.BLOCK_DESTROY)),
            new Loud(Noise.MUSIC, List.of(GameEvent.NOTE_BLOCK_PLAY)),
            new Loud(Noise.EXPLOSION, List.of(GameEvent.EXPLODE)));
}
