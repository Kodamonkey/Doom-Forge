package dev.doomforge.foe;

import dev.doomforge.DoomForge;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.core.Opening;
import java.util.OptionalDouble;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;

/**
 * Leaves someone unable to move or attack for a moment (fights design, 7.3). Server side. They still fall and can be
 * pushed. The ones in {@link #NEVER} are not staggered, and a {@link MakesBlows} has the last word on itself.
 */
public final class Stagger {
    /** {@code data/doomforge/tags/entity_type/never_staggered.json}. */
    public static final TagKey<EntityType<?>> NEVER = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(DoomForge.MOD_ID, "never_staggered"));
    private static final int SPARKS = 10;
    /** What a staggered creature in the air keeps of its speed each tick. */
    private static final double DRIFT = 0.8;

    private Stagger() {
    }

    /** Also cuts whatever blow it was making. A longer stagger already running is kept. */
    public static void apply(LivingEntity target, int ticks) {
        if (!(target.level() instanceof ServerLevel level) || !target.isAlive() || target.getType().is(NEVER)) {
            return;
        }
        if (target instanceof MakesBlows own) {
            ticks = own.onStagger(ticks);
        }
        if (ticks <= 0) {
            return;
        }
        Strikes strikes = Strikes.existing(target);
        if (strikes != null) {
            strikes.cut();
        }
        long until = level.getGameTime() + ticks;
        Long running = target.getExistingDataOrNull(FoeAttachments.STAGGERED);
        if (running != null && running >= until) {
            return;
        }
        target.setData(FoeAttachments.STAGGERED, until);
        target.setData(FoeAttachments.MOVE, FoeMove.stagger(target, ticks));
        target.stopUsingItem();
        hold(target);
        level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.8), target.getZ(), SPARKS,
                target.getBbWidth() * 0.4, 0.15, target.getBbWidth() * 0.4, 0.25);
        FoeSounds.stagger(target);
        if (target.getVehicle() instanceof Mob mount) {
            apply(mount, ticks);
        }
    }

    public static boolean active(LivingEntity target) {
        Long until = target.getExistingDataOrNull(FoeAttachments.STAGGERED);
        return until != null && target.level().getGameTime() < until;
    }

    /**
     * The speed that somebody would have if nothing here held them in place, or empty if nothing does. Both sides: the
     * game tells each client the modifiers of its player.
     */
    public static OptionalDouble speedIfFree(LivingEntity entity) {
        AttributeInstance held = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (held == null || !Root.in(held)) {
            return OptionalDouble.empty();
        }
        AttributeInstance free = new AttributeInstance(Attributes.MOVEMENT_SPEED, changed -> {});
        free.replaceFrom(held);
        Root.lift(free);
        return OptionalDouble.of(free.getValue());
    }

    /** The stagger under way leaves it open to one critical, and everybody sees it. Nothing without the new core. */
    public static void open(LivingEntity target) {
        open(target, false);
    }

    /** @param byParry a parry made it */
    public static void open(LivingEntity target, boolean byParry) {
        if (ServerConfig.newCore() && active(target)) {
            target.getData(FoeAttachments.OPENING).open(target.level().getGameTime(),
                    target.getData(FoeAttachments.STAGGERED), byParry);
            tell(target, true);
        }
    }

    /**
     * Whether a critical that a player asks for now takes its opening: they see it a little later than it is.
     *
     * @param since when everybody was told of it: {@link FoeMove#toldAt}
     */
    public static boolean grants(LivingEntity target, long since) {
        Opening opening = target.getExistingDataOrNull(FoeAttachments.OPENING);
        return opening != null && opening.grants(since, target.level().getGameTime());
    }

    /** Whether a parry of now has left it open. */
    public static boolean openedByParry(LivingEntity target) {
        Opening opening = target.getExistingDataOrNull(FoeAttachments.OPENING);
        return opening != null && opening.byParry(target.level().getGameTime());
    }

    /** That opening has been used: it is only staggered. */
    public static void close(LivingEntity target, long since) {
        Opening opening = target.getExistingDataOrNull(FoeAttachments.OPENING);
        if (opening != null) {
            opening.close(since);
        }
        FoeMove move = FoeMove.of(target);
        if (move != null && move.open() && move.toldAt() == since) {
            tell(target, false);
        }
    }

    private static void tell(LivingEntity target, boolean open) {
        FoeMove move = FoeMove.of(target);
        if (move != null && move.staggered()) {
            target.setData(FoeAttachments.MOVE, move.opened(open, target));
        }
    }

    /** Before its own tick. */
    static void tick(LivingEntity entity) {
        Long until = entity.getExistingDataOrNull(FoeAttachments.STAGGERED);
        if (until == null) {
            return;
        }
        if (entity.isAlive() && entity.level().getGameTime() < until) {
            hold(entity);
        } else {
            entity.removeData(FoeAttachments.STAGGERED);
            entity.removeData(FoeAttachments.MOVE);
            Root.STAGGERED.release(entity);
            if (entity instanceof Mob mob) {
                think(mob, true);
            }
        }
    }

    /** Minecraft hands the controls back to a mob every few ticks, so they are taken away on each one. */
    private static void hold(LivingEntity entity) {
        Root.STAGGERED.hold(entity);
        if (!(entity instanceof Mob mob)) {
            return;
        }
        think(mob, false);
        mob.getNavigation().stop();
        restBrain(mob.getBrain());
        if (mob instanceof Creeper creeper && !creeper.isIgnited()) {
            creeper.setSwellDir(-1);
        }
        if (mob.isNoGravity()) {
            mob.setDeltaMovement(mob.getDeltaMovement().scale(DRIFT));
        }
    }

    private static void think(Mob mob, boolean allowed) {
        mob.goalSelector.setControlFlag(Goal.Flag.MOVE, allowed);
        mob.goalSelector.setControlFlag(Goal.Flag.LOOK, allowed);
        mob.goalSelector.setControlFlag(Goal.Flag.JUMP, allowed);
    }

    /** The monsters of the Nether do not use goals: this is what keeps them from striking. */
    static void restBrain(Brain<?> brain) {
        if (brain.checkMemory(MemoryModuleType.ATTACK_COOLING_DOWN, MemoryStatus.REGISTERED)) {
            brain.setMemoryWithExpiry(MemoryModuleType.ATTACK_COOLING_DOWN, true, 2);
        }
    }
}
