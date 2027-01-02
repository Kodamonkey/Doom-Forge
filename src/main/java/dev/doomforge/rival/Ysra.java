package dev.doomforge.rival;

import dev.doomforge.config.SwornConfig;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.rival.core.ArcanistTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Moods;
import dev.doomforge.rival.core.Pillars;
import dev.doomforge.rival.core.Pillars.Place;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.rival.core.YsraBlows;
import dev.doomforge.rival.core.YsraMind;
import dev.doomforge.rival.core.YsraTuning;
import dev.doomforge.sorcery.SorceryParticles;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The Veiled, at the top of her tower (first version design, section 12). She goes from pillar to pillar, casts three
 * bolts at once and, badly hurt, puts out the light. Whoever falls finds her waiting where she was.
 */
public class Ysra extends RenegadeArcanist implements Guardian {
    public static final double SCALE = 1.15;
    /** Ticks in which she dies. */
    public static final int DIES = 60;
    /** This much lower than her floor, whoever she fights has fallen from it. */
    public static final double FALLEN = 4;
    /** How far away whoever has fallen may land. */
    private static final double FALLS_WITHIN = 160;
    private static final int LOOKS_EVERY = 5;
    /** Without an arena, as far as her light reaches. */
    private static final double NO_ARENA = 11;
    private static final int MARKS_EVERY = 2;
    private static final EntityDataAccessor<Boolean> DARK = SynchedEntityData.defineId(Ysra.class, EntityDataSerializers.BOOLEAN);
    /** Her floor, for whoever has to find it in the dark. Written once the light goes out. */
    private static final EntityDataAccessor<CompoundTag> FLOOR = SynchedEntityData.defineId(Ysra.class, EntityDataSerializers.COMPOUND_TAG);
    /** Where she is going to be while she is {@link Stance#FADING}. */
    private static final EntityDataAccessor<Vector3f> MARK = SynchedEntityData.defineId(Ysra.class, EntityDataSerializers.VECTOR3);

    /**
     * What there is of her place.
     *
     * @param middle  on the floor
     * @param pillars foot of each one, whether or not it still stands
     */
    public record Floor(Vec3 middle, double radius, List<BlockPos> pillars) {
    }

    @Nullable
    private Arena arena;
    /** She was saved in the dark, until she has a mind to put it in. */
    private boolean wasDark;
    /** Where she would go if she went now. */
    @Nullable
    private Vec3 next;
    @Nullable
    private Vec3 goingTo;
    private boolean fallen;
    /** Client only. */
    @Nullable
    private Floor floor;
    private float opened;
    private float openedBefore;
    private float folded;
    private float foldedBefore;

    public Ysra(EntityType<? extends Ysra> type, Level level) {
        super(type, level);
        xpReward = 100;
    }

    static AttributeSupplier.Builder attributes() {
        return Rival.attributes(YsraTuning.defaults().arcanist().body()).add(Attributes.SCALE, SCALE);
    }

    @Override
    public FoeRank rank() {
        return FoeRank.GUARDIAN;
    }

    @Override
    protected ArcanistTuning tuning() {
        return SwornConfig.ysra().arcanist();
    }

    @Override
    protected double walkingPace() {
        return super.walkingPace() * YsraTuning.LIGHTNESS;
    }

    @Override
    protected Mind createMind(long now) {
        YsraMind mind = new YsraMind(SwornConfig.ysra(), random::nextFloat, now);
        if (wasDark) {
            mind.darken();
        }
        return mind;
    }

    private YsraMind ysra() {
        return (YsraMind) mind();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DARK, false);
        builder.define(MARK, new Vector3f());
        builder.define(FLOOR, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FLOOR.equals(key)) {
            floor = null;
        }
    }

    /** Where the edge and the pillars are, as this side was told. */
    public final Floor floor() {
        if (floor == null) {
            CompoundTag tag = entityData.get(FLOOR);
            floor = tag.isEmpty() ? new Floor(position(), NO_ARENA, List.of())
                    : new Floor(new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")), tag.getDouble("radius"),
                            Arrays.stream(tag.getLongArray("pillars")).mapToObj(BlockPos::of).toList());
        }
        return floor;
    }

    private void tellFloor() {
        Vec3 middle = home() != null ? home() : position();
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", middle.x);
        tag.putDouble("y", middle.y);
        tag.putDouble("z", middle.z);
        tag.putDouble("radius", arena != null ? arena.radius() : NO_ARENA);
        tag.putLongArray("pillars", arena == null ? new long[0] : arena.pillars().stream().mapToLong(BlockPos::asLong).toArray());
        entityData.set(FLOOR, tag);
    }

    /** How open her needles are, from 0 to 1. Client only. */
    public final float opened(float partialTick) {
        return Mth.lerp(partialTick, openedBefore, opened);
    }

    /** How much of her is on her way elsewhere, from 0 to 1. Client only. */
    public final float folded(float partialTick) {
        return Mth.lerp(partialTick, foldedBefore, folded);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            openedBefore = opened;
            opened = Mth.clamp(opened + (drawn() || stance() == Stance.STARING ? 0.09F : -0.06F), 0, 1);
            foldedBefore = folded;
            // A fire or a poison may kill her on the way: she comes back to be seen falling.
            folded = Mth.clamp(folded + (stance() == Stance.FADING && isAlive() ? 0.17F : -0.2F), 0, 1);
        }
    }

    /** With the needles and what she wears on her head. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.2, 1.4, 1.2);
    }

    /** She has put out the light. */
    public final boolean dark() {
        return entityData.get(DARK);
    }

    /** Where the light on the floor says that she is going to be, or null. */
    @Nullable
    public final Vec3 mark() {
        return stance() == Stance.FADING && isAlive() ? new Vec3(entityData.get(MARK)) : null;
    }

    // Her place.

    @Override
    public void settle(Arena arena) {
        this.arena = arena;
        settleAt(Vec3.atBottomCenterOf(arena.centre()));
    }

    @Nullable
    @Override
    public Arena arena() {
        return arena;
    }

    @Override
    protected Moods.Tuning moods() {
        Moods.Tuning common = super.moods();
        return new Moods.Tuning(SwornConfig.salute(), common.unreachable(), arena != null ? arena.radius() + 1 : common.leash());
    }

    @Override
    protected boolean keepsStill() {
        return true;
    }

    @Override
    protected boolean keepsHome() {
        return true;
    }

    @Override
    protected boolean seeksRevenge() {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public EmberSource prize() {
        return EmberSource.YSRA;
    }

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.PURPLE;
    }

    /** She does not go down after anybody: she knows that they have to come back up. */
    @Override
    protected boolean canReach(LivingEntity target) {
        return below(target) || super.canReach(target);
    }

    @Override
    protected int remembers() {
        return fallen ? SwornConfig.waits() : super.remembers();
    }

    /** From the top of her tower the wings take anybody a long way. */
    @Override
    protected double follows() {
        return fallen ? FALLS_WITHIN : super.follows();
    }

    private boolean below(LivingEntity who) {
        Vec3 home = home();
        return home != null && who.getY() < home.y - FALLEN;
    }

    // The fight.

    @Override
    protected int drawsAfter() {
        return Math.max(1, SwornConfig.salute() - 20);
    }

    @Override
    protected void onDraw() {
        RivalSounds.play(this, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.2F, 0.6F);
        RivalSounds.play(this, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 0.6F);
    }

    @Override
    protected void onDuel(LivingEntity target, long now) {
        if (tickCount % LOOKS_EVERY == 0) {
            next = stance() == Stance.FADING ? null : choose();
        }
        ysra().told(getHealth() / getMaxHealth(), below(target), next != null);
    }

    /** The foot of another pillar with nobody near, or null. */
    @Nullable
    private Vec3 choose() {
        Vec3 home = home();
        if (home == null) {
            return null;
        }
        Place middle = new Place(home.x, home.z);
        List<Place> open = new ArrayList<>();
        if (arena != null && !arena.pillars().isEmpty()) {
            for (BlockPos foot : arena.pillars()) {
                BlockState still = level().getBlockState(foot);
                if (!still.getCollisionShape(level(), foot).isEmpty()) {
                    open.add(Pillars.beside(new Place(foot.getX() + 0.5, foot.getZ() + 0.5), middle));
                }
            }
        } else {
            open.addAll(Pillars.without(middle));
        }
        open.removeIf(place -> standing(place, home.y) == null);
        List<Place> people = new ArrayList<>();
        for (var player : level().players()) {
            if (player.isAlive() && !player.isSpectator() && Math.abs(player.getY() - home.y) < FALLEN) {
                people.add(new Place(player.getX(), player.getZ()));
            }
        }
        if (getTarget() != null && !(getTarget() instanceof ServerPlayer)) {
            people.add(new Place(getTarget().getX(), getTarget().getZ()));
        }
        Place found = Pillars.next(open, new Place(getX(), getZ()), people, ysra().numbers().blink().clear(), random::nextFloat);
        return found == null ? null : standing(found, home.y);
    }

    /** Where she would stand there: on something, and with room for her. A step up or down at most. */
    @Nullable
    private Vec3 standing(Place at, double y) {
        for (double up : new double[] {0, 1, -1}) {
            Vec3 spot = new Vec3(at.x(), Math.floor(y + 0.01) + up, at.z());
            BlockPos under = BlockPos.containing(spot).below();
            if (level().getBlockState(under).isFaceSturdy(level(), under, Direction.UP)
                    && level().noCollision(this, getDimensions(getPose()).makeBoundingBox(spot))
                    && level().getFluidState(under.above()).isEmpty()) {
                return spot;
            }
        }
        return null;
    }

    @Override
    protected void onStance(Stance stance) {
        super.onStance(stance);
        if (stance == Stance.FADING) {
            goingTo = next;
            next = null;
            Vec3 to = goingTo != null ? goingTo : position();
            entityData.set(MARK, to.toVector3f());
            veils(position(), 24);
            RivalSounds.play(this, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1, 0.8F);
            level().playSound(null, to.x, to.y, to.z, SoundEvents.AMETHYST_BLOCK_RESONATE, getSoundSource(), 1.6F, 1.5F);
        } else if (stance == Stance.STARING) {
            RivalSounds.play(this, SoundEvents.ILLUSIONER_AMBIENT, 1.2F, 0.5F);
        }
    }

    private void veils(Vec3 at, int count) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.WITCH, at.x, at.y + 1.1, at.z, count, 0.3, 0.6, 0.3, 0);
            level.sendParticles(SorceryParticles.ARCANE_DUST_SMALL, at.x, at.y + 1.1, at.z, count / 2, 0.3, 0.6, 0.3, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        Stance before = mind().stance();
        super.customServerAiStep();
        Stance now = mind().stance();
        if (now == Stance.FADING) {
            showWay();
        } else if (before == Stance.FADING && goingTo != null) {
            arrive(goingTo);
            goingTo = null;
        }
        LivingEntity target = getTarget();
        boolean down = target != null && below(target);
        if (fallen && !down && target != null) {
            seesAgain(); // They are about to step on her floor: she has not waited all this time to give up now.
        }
        fallen = down;
        if (entityData.get(DARK) != ysra().dark()) {
            tellFloor();
            entityData.set(DARK, ysra().dark());
            dressBar(ysra().dark() ? BossEvent.BossBarColor.WHITE : barColor(), getDisplayName());
        }
        Vec3 home = home();
        if (home != null && getY() < home.y - FALLEN && !onGround()) {
            // Thrown off her own tower: she is back before the ground is.
            comeOut(home);
        }
    }

    /** Whoever looks at the pillars sees where; whoever does not hears it. */
    private void showWay() {
        if (goingTo != null && tickCount % MARKS_EVERY == 0 && level() instanceof ServerLevel level) {
            level.sendParticles(SorceryParticles.ARCANE_DUST_SMALL, goingTo.x, goingTo.y + 0.9, goingTo.z, 5, 0.25, 0.6, 0.25, 0);
        }
    }

    private void arrive(Vec3 to) {
        YsraTuning.Blink blink = ysra().numbers().blink();
        LivingEntity taken = level().getNearestPlayer(to.x, to.y, to.z, blink.taken(), p -> p.isAlive() && !p.isSpectator());
        if (taken == null && getTarget() != null && getTarget().position().distanceTo(to) < blink.taken()) {
            taken = getTarget();
        }
        if (taken != null) {
            // Somebody stands on it: she comes out where she was, and reels.
            veils(position(), 16);
            RivalSounds.play(this, SoundEvents.ILLUSIONER_HURT, 1, 0.6F);
            Stagger.apply(this, blink.lost());
            return;
        }
        comeOut(to);
        ysra().arrived(level().getGameTime());
    }

    private void comeOut(Vec3 at) {
        setDeltaMovement(Vec3.ZERO);
        teleportTo(at.x, at.y, at.z);
        resetFallDistance();
        getNavigation().stop();
        if (getTarget() != null) {
            lookAt(getTarget(), 360, 30);
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
        }
        veils(at, 30);
        RivalSounds.play(this, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.2F, 1.3F);
    }

    @Override
    public void onBlowStart(Blow blow) {
        super.onBlowStart(blow);
        if (blow.id().equals(YsraBlows.DARK)) {
            RivalSounds.play(this, SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 2, 0.6F);
            RivalSounds.play(this, SoundEvents.BEACON_DEACTIVATE, 1.6F, 0.5F);
        } else if (blow.id().equals(YsraBlows.FAN)) {
            RivalSounds.play(this, SoundEvents.ILLUSIONER_CAST_SPELL, 1, 1.4F);
        }
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        super.onBlowImpact(blow, hurt);
        if (blow.id().equals(YsraBlows.FAN)) {
            LivingEntity target = Strikes.of(this).target();
            YsraTuning.Fan fan = ysra().numbers().fan();
            for (int side = -1; side <= 1; side++) {
                fire(target, fan.damage(), side * fan.turn());
            }
        } else if (blow.id().equals(YsraBlows.DARK)) {
            ysra().darken();
            RivalSounds.play(this, SoundEvents.FIRE_EXTINGUISH, 1.4F, 0.5F);
            RivalSounds.play(this, SoundEvents.WARDEN_HEARTBEAT, 2, 0.6F);
        }
    }

    @Override
    public int onStagger(int ticks) {
        return ysra().reels(ticks);
    }

    /** Her veils take part of it unless she is casting, or staggered. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || source.getEntity() == null || source.getEntity() == this || !isAlive()) {
            return super.hurt(source, amount);
        }
        boolean open = Strikes.of(this).busy() || Stagger.active(this);
        return super.hurt(source, amount * ysra().takes(open));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    public float getVoicePitch() {
        return 1.25F + random.nextFloat() * 0.1F;
    }

    // Her end.

    @Override
    protected void reward(ServerPlayer winner) {
    }

    @Override
    protected void onDefeat(ServerLevel level, @Nullable ServerPlayer winner) {
        entityData.set(DARK, false);
        RivalSounds.play(this, SoundEvents.BEACON_ACTIVATE, 1.6F, 0.8F);
        Vigil.fallen(level, this, arena, prize(), Seal.YSRA, "veiled_needle", winner);
    }

    /** The veils come down with nobody in them. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (deathTime % 3 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.2, getZ(), 2, 0.3, 0.5, 0.3, 0.03);
        }
        if (deathTime >= DIES && !isRemoved()) {
            RivalSounds.play(this, SoundEvents.AMETHYST_BLOCK_BREAK, 1, 0.5F);
            level.broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        Vigil.save(tag, arena);
        tag.putBoolean("Dark", dark() && fighting());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        arena = Vigil.read(tag);
        wasDark = tag.getBoolean("Dark");
    }
}
