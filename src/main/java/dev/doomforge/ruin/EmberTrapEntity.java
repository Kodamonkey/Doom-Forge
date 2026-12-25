package dev.doomforge.ruin;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.doomforge.config.GormConfig;
import dev.doomforge.config.RuinConfig;
import dev.doomforge.config.SwornConfig;
import dev.doomforge.murk.MurkSpawns;
import dev.doomforge.path.ClearedPlaces;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.rival.Arena;
import dev.doomforge.rival.Guardian;
import dev.doomforge.ruin.core.TrapClock;
import dev.doomforge.ruin.core.TrapClock.Event;
import dev.doomforge.ruin.core.TrapClock.Guard;
import dev.doomforge.ruin.core.TrapClock.Phase;
import dev.doomforge.ruin.core.TrapPlan;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.slf4j.Logger;

/** What sleeps in an {@link EmberTrapBlock}: who comes out, when, and whether its guardian is still about. */
public final class EmberTrapEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int LOOK_EVERY = 5;
    private static final int TRIES = 24;
    /** Nobody comes out closer than this to a player. */
    private static final double ROOM = 3;
    /** Beyond the arena, somebody this close is still around. */
    private static final int AROUND = 24;

    private static final Codec<TrapPlan.Group> GROUP = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("kind").forGetter(TrapPlan.Group::kind),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(TrapPlan.Group::count)
    ).apply(i, TrapPlan.Group::new));
    private static final Codec<TrapPlan> PLAN = RecordCodecBuilder.create(i -> i.group(
            GROUP.listOf().fieldOf("groups").forGetter(TrapPlan::groups),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("wake", 8).forGetter(TrapPlan::wake)
    ).apply(i, TrapPlan::new));

    private record Place(EntityType<?> type, BlockPos at) {
    }

    private TrapPlan plan = TrapPlan.of(8);
    @Nullable
    private Arena arena;
    private TrapClock clock = new TrapClock(false);
    @Nullable
    private UUID guardian;
    /** The same one, while it has not been unloaded: only it can say that it died. */
    @Nullable
    private Entity known;
    /** Guardians that were given up for lost: if one of them turns up again, there would be two. */
    private final Set<UUID> strays = new HashSet<>();
    private List<Place> places = List.of();
    private int age;

    public EmberTrapEntity(BlockPos pos, BlockState state) {
        super(RuinRegistry.TRAP_ENTITY.get(), pos, state);
    }

    void arm(TrapPlan plan, @Nullable Arena arena) {
        this.plan = plan;
        this.arena = arena;
        clock = new TrapClock(arena != null);
        setChanged();
    }

    void spend() {
        clock.spend();
        guardian = null;
        known = null;
        strays.clear();
        settle();
    }

    public Phase phase() {
        return clock.phase();
    }

    /** Where its guardian fights, if it keeps one. */
    public Optional<Arena> arena() {
        return Optional.ofNullable(arena);
    }

    /** Who came out of it and has to die before it is spent, if it keeps a guardian and that one is out. */
    public Optional<UUID> guardian() {
        return Optional.ofNullable(guardian);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, EmberTrapEntity trap) {
        trap.tick((ServerLevel) level, pos);
    }

    private void tick(ServerLevel level, BlockPos pos) {
        // They do not all look at once.
        boolean looks = (++age + pos.hashCode()) % LOOK_EVERY == 0;
        Phase before = clock.phase();
        if (before == Phase.RISING) {
            smoke(level);
        } else if (!looks) {
            return;
        }
        boolean peaceful = level.getDifficulty() == Difficulty.PEACEFUL;
        boolean seen = before == Phase.ARMED && !peaceful && RuinConfig.traps() && !types().isEmpty()
                && level.players().stream().anyMatch(p -> sees(level, pos, p));
        Event event = Event.NONE;
        for (int i = before == Phase.OUT ? LOOK_EVERY : 1; i > 0 && event == Event.NONE; i--) {
            event = before == Phase.OUT ? clock.tick(false, peaceful, guard(level), somebodyAround(level))
                    : clock.tick(seen, peaceful, Guard.THERE, false);
        }
        switch (event) {
            case MARK -> mark(level, pos);
            case RELEASE -> release(level, pos);
            case REARM -> rearm();
            case NONE -> { }
        }
        if (clock.phase() != before) {
            settle();
        }
    }

    /** What it looks like follows what it is. */
    private void settle() {
        setChanged();
        remember();
        if (level != null) {
            level.setBlock(worldPosition, getBlockState().setValue(EmberTrapBlock.LOOK,
                    EmberTrapBlock.Look.of(clock.phase())), Block.UPDATE_ALL);
        }
    }

    /** Also when it is loaded, for those spent before anybody kept count. */
    private void remember() {
        if (arena != null && clock.phase() == Phase.SPENT && !plan.groups().isEmpty() && level instanceof ServerLevel here) {
            ClearedPlaces.spent(here, plan.groups().getFirst().kind(), worldPosition);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        remember();
    }

    private static boolean fights(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private boolean sees(ServerLevel level, BlockPos pos, ServerPlayer player) {
        Vec3 over = Vec3.atBottomCenterOf(pos).add(0, 1.3, 0);
        if (!fights(player) || player.distanceToSqr(over) > plan.wake() * plan.wake()) {
            return false;
        }
        return clear(level, player.getEyePosition(), over, player);
    }

    private static boolean clear(ServerLevel level, Vec3 from, Vec3 to, @Nullable Entity who) {
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                who == null ? CollisionContext.empty()
                        : CollisionContext.of(who)));
        return hit.getType() == HitResult.Type.MISS;
    }

    /** One type for each mob that is to come out. Those that are not in the game, or were turned off, are left out. */
    private List<EntityType<?>> types() {
        List<EntityType<?>> types = new ArrayList<>();
        for (TrapPlan.Group group : plan.groups()) {
            Optional.ofNullable(ResourceLocation.tryParse(group.kind())).filter(SwornConfig::wakes).filter(GormConfig::allows)
                    .flatMap(BuiltInRegistries.ENTITY_TYPE::getOptional)
                    .ifPresent(type -> {
                        for (int i = 0; i < group.count(); i++) {
                            types.add(type);
                        }
                    });
        }
        return types;
    }

    private void mark(ServerLevel level, BlockPos pos) {
        List<Place> found = new ArrayList<>();
        for (EntityType<?> type : types()) {
            found.add(new Place(type, arena != null ? arena.centre() : standing(level, pos, type)));
        }
        places = found;
        level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1.2F, 0.5F);
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.HOSTILE, 1.2F, 0.6F);
    }

    private void smoke(ServerLevel level) {
        for (Place p : places) {
            double x = p.at.getX() + 0.5;
            double y = p.at.getY() + 0.1;
            double z = p.at.getZ() + 0.5;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 3, 0.25, 0.3, 0.25, 0.01);
            level.sendParticles(ProgressRegistry.EMBER.get(), x, y, z, 3, 0.3, 0.1, 0.3, 0.06);
        }
    }

    private void release(ServerLevel level, BlockPos pos) {
        for (Place p : places) {
            BlockPos at = arena == null && crowded(level, p.at) ? standing(level, pos, p.type) : p.at;
            Mob mob = MurkSpawns.spawn(level, p.type, at, MobSpawnType.TRIGGERED);
            if (mob == null) {
                continue;
            }
            mob.setPersistenceRequired();
            ServerPlayer target = nearest(level, at);
            if (target != null) {
                mob.lookAt(target, 180, 180);
                mob.setYHeadRot(mob.getYRot());
                mob.setYBodyRot(mob.getYRot());
                mob.setTarget(target);
            }
            level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 0.8, mob.getZ(), 14, 0.3, 0.6, 0.3, 0.04);
            level.sendParticles(ProgressRegistry.EMBER.get(), mob.getX(), mob.getY() + 0.8, mob.getZ(), 24, 0.3, 0.6, 0.3, 0.14);
            if (arena != null) {
                guardian = mob.getUUID();
                known = mob;
                if (mob instanceof Guardian boss) {
                    boss.settle(arena);
                }
            }
        }
        places = List.of();
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.8F, 0.6F);
    }

    @Nullable
    private static ServerPlayer nearest(ServerLevel level, BlockPos at) {
        return level.getNearestPlayer(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 32,
                p -> p instanceof ServerPlayer player && fights(player)) instanceof ServerPlayer player ? player : null;
    }

    private static boolean crowded(ServerLevel level, BlockPos at) {
        return level.hasNearbyAlivePlayer(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, ROOM);
    }

    /** Close to the embers, in the same room, and not on top of anybody. */
    private static BlockPos standing(ServerLevel level, BlockPos pos, EntityType<?> type) {
        Vec3 over = Vec3.atBottomCenterOf(pos).add(0, 1.3, 0);
        BlockPos second = pos.above();
        for (int i = 0; i < TRIES; i++) {
            BlockPos at = MurkSpawns.ground(level, MurkSpawns.ring(level.random, pos, 1, i < TRIES / 2 ? 3 : 5), type, 2);
            if (at != null && clear(level, over, Vec3.atBottomCenterOf(at).add(0, 1.3, 0), null)) {
                if (!crowded(level, at)) {
                    return at;
                }
                second = at;
            }
        }
        return second;
    }

    private Guard guard(ServerLevel level) {
        strays.removeIf(id -> {
            Entity stray = level.getEntity(id);
            if (stray != null) {
                stray.discard();
            }
            return stray != null;
        });
        if (guardian == null) {
            return Guard.GONE;
        }
        Entity here = level.getEntity(guardian);
        if (here != null) {
            known = here;
        }
        if (known instanceof Mob mob && mob.isDeadOrDying()
                || known != null && known.getRemovalReason() == Entity.RemovalReason.KILLED) {
            return Guard.DEAD;
        }
        return here != null ? Guard.THERE : Guard.GONE;
    }

    private boolean somebodyAround(ServerLevel level) {
        if (arena == null) {
            return false;
        }
        double far = arena.radius() + AROUND;
        Vec3 centre = Vec3.atCenterOf(arena.centre());
        return level.players().stream().anyMatch(p -> fights(p) && p.distanceToSqr(centre) <= far * far);
    }

    private void rearm() {
        places = List.of();
        if (guardian != null) {
            strays.add(guardian);
            guardian = null;
            known = null;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        put(tag, "plan", PLAN, plan);
        if (arena != null) {
            put(tag, "arena", Arena.CODEC, arena);
        }
        tag.putString("phase", clock.phase().name());
        if (guardian != null) {
            tag.putUUID("guardian", guardian);
        }
        if (!strays.isEmpty()) {
            put(tag, "strays", UUIDUtil.CODEC.listOf(), List.copyOf(strays));
        }
    }

    /** What cannot be read is left empty: such a trap never wakes, and the world opens. */
    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        plan = get(tag, "plan", PLAN).orElseGet(() -> TrapPlan.of(8));
        arena = get(tag, "arena", Arena.CODEC).orElse(null);
        Phase phase = Phase.ARMED;
        for (Phase p : Phase.values()) {
            phase = p.name().equals(tag.getString("phase")) ? p : phase;
        }
        clock = new TrapClock(arena != null, phase);
        guardian = tag.hasUUID("guardian") ? tag.getUUID("guardian") : null;
        strays.clear();
        get(tag, "strays", UUIDUtil.CODEC.listOf()).ifPresent(strays::addAll);
    }

    private static <T> void put(CompoundTag tag, String name, Codec<T> codec, T value) {
        codec.encodeStart(NbtOps.INSTANCE, value).resultOrPartial(e -> LOGGER.error("Ember trap, {}: {}", name, e))
                .ifPresent(t -> tag.put(name, t));
    }

    private static <T> Optional<T> get(CompoundTag tag, String name, Codec<T> codec) {
        Tag found = tag.get(name);
        return found == null ? Optional.empty()
                : codec.parse(NbtOps.INSTANCE, found).resultOrPartial(e -> LOGGER.warn("Ember trap, {}: {}", name, e));
    }
}
