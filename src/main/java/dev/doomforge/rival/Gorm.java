package dev.doomforge.rival;

import dev.doomforge.combat.CombatParticles;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.GormConfig;
import dev.doomforge.config.RivalConfig;
import dev.doomforge.deep.FloorMark;
import dev.doomforge.deep.core.MarkShape;
import dev.doomforge.deep.net.MomentPayload;
import dev.doomforge.foe.GroundWave;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.foe.core.Lunge;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.rival.core.GormBlows;
import dev.doomforge.rival.core.GormCrust;
import dev.doomforge.rival.core.GormGround;
import dev.doomforge.rival.core.GormMind;
import dev.doomforge.rival.core.GormPose;
import dev.doomforge.rival.core.GormRain;
import dev.doomforge.rival.core.GormTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Mood;
import dev.doomforge.rival.core.Moods;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Stance;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Anvilbreaker: what was left of the master of the castings when the metal stopped halfway. His crust lets little
 * through; he opens it himself, running into the pillars of his own hall.
 */
public class Gorm extends Rival implements Guardian {
    /** What he does with his body when it is not a blow. Sent by ordinal: only append. */
    public enum Act { SEATED, RISING, UP }

    /** From the first look to the first step; {@link #ROARS} of them in, he roars. */
    public static final int RISE_TICKS = 52;
    public static final int ROARS = 30;
    public static final int DEATH_TICKS = 70;
    private static final EntityDataAccessor<Byte> ACT = SynchedEntityData.defineId(Gorm.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> LOOSE = SynchedEntityData.defineId(Gorm.class, EntityDataSerializers.BOOLEAN);
    /** All that weight turns slowly: that is how one gets behind him. */
    private static final float TURN = 6;
    /** From here he notices whoever comes in, and gets up. */
    private static final double WAKES = 14;
    /** Whoever leaves the hall is forgotten after this long, and with them the whole fight. */
    private static final int LETS_GO = 60;
    private static final double LEASH = 40;
    /** A parry throws his arm back, no more. */
    private static final int THROWN_BACK = 30;
    /** Below this share a blow has met the crust. */
    private static final float STOPPED = 0.3F;
    private static final int UP_TO = 11;
    private static final double STEPS_HOME = 3.5;
    /** Ticks under his own floor before he fills whatever he is in. */
    private static final int CLIMBS_AFTER = 20;

    @Nullable
    private Arena arena;
    @Nullable
    private GormGround ground;
    @Nullable
    private GormPillars pillars;
    private final List<FloorMark> marks = new ArrayList<>();
    private int balls;
    private int nextBall;
    private boolean ran;
    private int sunk;
    private boolean yields;
    private boolean asNew;
    private long insideAt;
    private Mood before = Mood.IDLE;
    private GormCrust.Way way = GormCrust.Way.PLAIN;
    private int wayAt = -1;
    private long clangAt;
    private int actSince = -100;
    /** Where the client left his body, to go on from there. Nothing uses it on a server. */
    public final Look look = new Look();

    /** The last pose that was drawn, and the one before the movement he is in. */
    public static final class Look {
        public final GormPose shown = new GormPose();
        public final GormPose before = new GormPose();
        @Nullable
        public Object move;
        public float since;
        public boolean known;
    }

    public Gorm(EntityType<? extends Gorm> type, Level level) {
        super(type, level);
        xpReward = 150;
    }

    // Who he is.

    private static GormTuning tuning() {
        return GormConfig.gorm();
    }

    @Override
    public FoeRank rank() {
        return FoeRank.GUARDIAN;
    }

    @Override
    protected RivalBody body() {
        return tuning().body();
    }

    @Override
    protected Mind createMind(long now) {
        return new GormMind(tuning(), random::nextFloat, now);
    }

    private GormMind gorm() {
        return (GormMind) mind();
    }

    @Override
    public EmberSource prize() {
        return EmberSource.GORM;
    }

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.RED;
    }

    @Override
    protected boolean seeksRevenge() {
        return false;
    }

    @Override
    protected Moods.Tuning moods() {
        return new Moods.Tuning(RISE_TICKS, RivalConfig.moods().unreachable(), LEASH);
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACT, (byte) 0);
        builder.define(LOOSE, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACT.equals(key)) {
            actSince = tickCount;
        }
    }

    public Act act() {
        return Act.values()[Mth.clamp(entityData.get(ACT), 0, Act.values().length - 1)];
    }

    /** Ticks since he began to do it, as far as this side knows. */
    public int actAge() {
        return tickCount - actSince;
    }

    /** Half broken: he burns inside and every blow has a second one. Both sides. */
    public boolean loose() {
        return entityData.get(LOOSE);
    }

    /** On his knees, with the core in sight. Both sides. */
    public boolean open() {
        return stance() == Stance.BROKEN;
    }

    // His hall.

    @Override
    public void settle(Arena place) {
        take(place);
        settleAt(Vec3.atBottomCenterOf(place.centre()));
        setYRot(yawTo(Vec3.atBottomCenterOf(place.entrance())));
        setYHeadRot(getYRot());
        setYBodyRot(getYRot());
        pillars.putBack();
    }

    private void take(Arena place) {
        arena = place;
        ground = new GormGround(place.radius());
        pillars = new GormPillars(place.pillars());
    }

    @Nullable
    @Override
    public Arena arena() {
        return arena;
    }

    private float yawTo(Vec3 at) {
        return (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90;
    }

    private Vec3 centre() {
        return arena == null ? position() : Vec3.atBottomCenterOf(arena.centre());
    }

    /** Whether somebody there is in the hall with him: not in the doorway, nor behind it. */
    private boolean within(Vec3 at) {
        if (arena == null) {
            return true;
        }
        Vec3 from = at.subtract(centre());
        return ground.holds(from.x, from.z, 0) && from.y > -3 && from.y < UP_TO;
    }

    /** Only whoever is in his hall; and for a moment whoever has just left it. */
    @Override
    public boolean canAttack(LivingEntity who) {
        return super.canAttack(who)
                && (within(who.position()) || who == getTarget() && level().getGameTime() - insideAt < LETS_GO);
    }

    /** What his foot and his arm do not reach, the slag does. */
    @Override
    protected boolean canReach(LivingEntity target) {
        return arena != null || getSensing().hasLineOfSight(target) || super.canReach(target);
    }

    @Nullable
    private ServerPlayer nearest(ServerLevel level, double far) {
        ServerPlayer best = null;
        for (ServerPlayer player : level.players()) {
            double distance = distance(this, player);
            if (distance < far && player.isAlive() && canAttack(player) && (arena != null || Math.abs(player.getY() - getY()) < UP_TO)) {
                far = distance;
                best = player;
            }
        }
        return best;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        asNew = arena != null;
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        if (asNew) {
            // The world was closed, or everybody was so far away that it stopped: it begins again.
            asNew = false;
            Vec3 home = centre();
            moveTo(home.x, home.y, home.z, getYRot(), 0);
            beginAgain(level);
        }
        LivingEntity target = getTarget();
        if (target != null && within(target.position())) {
            insideAt = level.getGameTime();
        }
        if (mood() != Mood.RETURNING && (target == null || !target.isAlive() || !canAttack(target))) {
            // One of two has fallen, or somebody comes in: he does not wait for Minecraft to look around.
            ServerPlayer next = nearest(level, mood() == Mood.IDLE ? WAKES : 2 * LEASH);
            if (next != null && (mood() != Mood.IDLE || getSensing().hasLineOfSight(next))) {
                setTarget(next);
            }
        }
        gorm().feel(getHealth() / getMaxHealth());
        super.customServerAiStep();
        Mood mood = mood();
        if (mood == Mood.RETURNING && home() != null && position().distanceTo(home()) < STEPS_HOME) {
            // For somebody this wide a path ends a block to the side.
            getNavigation().stop();
            getMoveControl().setWantedPosition(home().x, home().y, home().z, 1);
        }
        if (mood == Mood.IDLE && before != Mood.IDLE) {
            beginAgain(level);
        }
        before = mood;
        show(mood);
        rain(level);
        if (pillars != null) {
            pillars.tick(level);
        }
    }

    /** Nobody is left: he sits down, whole, and so is his hall. */
    private void beginAgain(ServerLevel level) {
        setHealth(getMaxHealth());
        gorm().rest(level.getGameTime());
        clearFloor();
        if (pillars != null) {
            pillars.putBack();
        }
    }

    private void show(Mood mood) {
        Act act = mood == Mood.IDLE ? Act.SEATED : mood == Mood.STARING ? Act.RISING : Act.UP;
        if (act != act()) {
            entityData.set(ACT, (byte) act.ordinal());
        }
        if (act == Act.RISING && actAge() == ROARS) {
            roar(0.55F);
            MomentPayload.shake((ServerLevel) level(), position(), 0.5F);
        }
        entityData.set(LOOSE, gorm().loose());
    }

    /** He never looks around while he fights, never leaves his hall, and turns as slowly as he weighs. */
    @Override
    public void tick() {
        float yaw = getYRot();
        Vec3 was = position();
        double meant = getDeltaMovement().horizontalDistance();
        super.tick();
        if (level().isClientSide || !isAlive() || isNoAi()) {
            return;
        }
        setYRot(Mth.approachDegrees(yaw, getYRot(), TURN));
        if (drawn()) {
            yBodyRot = getYRot();
        }
        if (arena != null) {
            Vec3 centre = centre();
            double half = getBbWidth() / 2;
            double[] in = ground.within(getX() - centre.x, getZ() - centre.z, half);
            double x = in[0] + centre.x;
            double z = in[1] + centre.z;
            if (Math.abs(x - getX()) + Math.abs(z - getZ()) > 1.0E-3) {
                setPos(x, getY(), z);
                horizontalCollision = true; // It stops him as a wall would.
            }
            if (ran && horizontalCollision && !runsInto(position().subtract(centre), half, position().subtract(was).horizontalDistance(), meant)
                    && pillars.touched((ServerLevel) level(), position(), half) == null) {
                horizontalCollision = false; // He scrapes along the wall and goes on.
            }
            sunk = getY() < centre.y - 0.9 ? sunk + 1 : 0;
            if (sunk > CLIMBS_AFTER && level() instanceof ServerLevel level) {
                climbOut(level, centre.y);
                sunk = 0;
            }
        }
    }

    private boolean runsInto(Vec3 at, double half, double went, double meant) {
        if (ground.leansOnCorner(at.x, at.z, half)) {
            Vec3 way = Vec3.directionFromRotation(0, getYRot());
            return Lunge.headOn(GormGround.intoCorner(at.x, at.z, way.x, way.z));
        }
        return Lunge.stops(went, meant);
    }

    /** Nobody buries him in his own hall: slag fills the pit under him, and lifts whoever is in it with him. */
    private void climbOut(ServerLevel level, double floor) {
        BlockPos low = BlockPos.containing(getX() - 1.5, Math.max(getY(), floor - 2), getZ() - 1.5);
        BlockPos high = BlockPos.containing(getX() + 1.5, floor - 0.5, getZ() + 1.5);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, AABB.encapsulatingFullBlocks(low, high))) {
            one.teleportTo(one.getX(), floor, one.getZ());
            one.resetFallDistance();
        }
        for (BlockPos at : BlockPos.betweenClosed(low, high)) {
            if (level.getBlockState(at).canBeReplaced()) {
                level.setBlockAndUpdate(at, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        }
        teleportTo(getX(), floor, getZ());
        say(SoundEvents.LAVA_EXTINGUISH, 1.6F, 0.5F);
        dust(level, position(), 30, 1.5);
    }

    @Override
    public float turnPerTick() {
        return TURN;
    }

    @Override
    protected float turnsBy() {
        return TURN;
    }

    // His blows.

    @Override
    public void onBlowStart(Blow blow) {
        ran = false;
    }

    @Override
    public void onBlowTick(Blow blow, int elapsed) {
        if (!(level() instanceof ServerLevel level) || !blow.id().equals(GormBlows.CHARGE)) {
            return;
        }
        if (elapsed < blow.windup()) {
            if (elapsed % 8 == 4) {
                // He scrapes the floor with his foot.
                dust(level, position(), 10, 0.7);
                say(SoundEvents.GRINDSTONE_USE, 1, 0.5F);
            }
            return;
        }
        if (Strikes.of(this).phase() != StrikePhase.ACTIVE) {
            return;
        }
        if (elapsed % 4 == 0) {
            dust(level, position(), 14, 0.8);
            say(SoundEvents.RAVAGER_STEP, 2.4F, 0.5F);
            MomentPayload.shake(level, position(), 0.2F);
        }
        if (elapsed > blow.windup() && horizontalCollision) {
            crash(level);
        }
    }

    /** The end of his run: a pillar, or only the wall. */
    private void crash(ServerLevel level) {
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        BlockPos pillar = pillars == null ? null : pillars.touched(level, position(), getBbWidth() / 2);
        say(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.4F, 0.6F);
        if (pillar == null) {
            say(SoundEvents.ANVIL_LAND, 1.2F, 0.5F);
            dust(level, position().add(ahead), 30, 0.8);
            MomentPayload.shake(level, position(), 0.5F);
            return;
        }
        pillars.bringDown(level, pillar, ahead);
        MomentPayload.shake(level, position(), 1);
        kneel(gorm().crashed(level.getGameTime()));
    }

    private void kneel(int ticks) {
        if (ticks <= 0) {
            return;
        }
        ran = false;
        yields = true;
        Stagger.apply(this, ticks);
        yields = false;
        say(SoundEvents.RAVAGER_STUNNED, 2.4F, 0.5F);
        say(SoundEvents.ANVIL_DESTROY, 1.6F, 0.5F);
        if (level() instanceof ServerLevel level) {
            Vec3 core = position().add(Vec3.directionFromRotation(0, getYRot()).scale(0.9)).add(0, 1.6, 0);
            level.sendParticles(ParticleTypes.LAVA, core.x, core.y, core.z, 24, 0.4, 0.4, 0.4, 0);
            level.sendParticles(ParticleTypes.FLAME, core.x, core.y, core.z, 30, 0.3, 0.3, 0.3, 0.12);
        }
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        ServerLevel level = (ServerLevel) level();
        switch (blow.id()) {
            case GormBlows.STOMP, GormBlows.STOMP_AGAIN -> {
                Vec3 at = position();
                dust(level, at, 50, 1.4);
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 10, 0.9, 0.1, 0.9, 0);
                say(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.4F, 0.55F);
                say(SoundEvents.ANVIL_LAND, 0.8F, 0.5F);
                MomentPayload.shake(level, at, 0.7F);
                GroundWave.start(level, this, at, GormBlows.WAVE, this::shock);
            }
            case GormBlows.SWEEP, GormBlows.SWEEP_BACK -> say(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6F, 0.4F);
            case GormBlows.RAIN -> {
                balls = GormRain.balls(gorm().loose());
                nextBall = tickCount;
                say(SoundEvents.FIRECHARGE_USE, 2, 0.4F);
                say(SoundEvents.LAVA_POP, 2, 0.5F);
            }
            case GormBlows.CHARGE -> {
                ran = true;
                say(SoundEvents.RAVAGER_ROAR, 2, 0.6F);
            }
            default -> { }
        }
    }

    /** It does not go through the door, nor through the wall. */
    private void shock(LivingEntity caught) {
        if (isAlive() && within(caught.position()) && (caught instanceof Player || caught == getTarget())) {
            Strikes.harm(this, gorm().blows().wave(), caught);
        }
    }

    @Override
    public void onBlowsOver(boolean cut) {
        super.onBlowsOver(cut);
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (ran && !cut) {
            kneel(gorm().missed(pillars == null ? 0 : pillars.left(level), level.getGameTime()));
        }
        ran = false;
        turnTo(level);
    }

    /** With more than one in the hall, nobody has him all the time. */
    private void turnTo(ServerLevel level) {
        List<ServerPlayer> all = level.players().stream()
                .filter(p -> p.isAlive() && distance(this, p) < LEASH && within(p.position()) && canAttack(p)).toList();
        if (all.size() > 1 && getTarget() != null) {
            setTarget(all.get(random.nextInt(all.size())));
        }
    }

    // The slag.

    private void rain(ServerLevel level) {
        marks.removeIf(Entity::isRemoved);
        if (balls <= 0 || tickCount < nextBall) {
            return;
        }
        balls--;
        nextBall = tickCount + GormRain.APART;
        LivingEntity target = getTarget();
        if (target == null) {
            balls = 0;
            return;
        }
        Vec3 centre = centre();
        List<double[]> taken = marks.stream().map(m -> new double[] {m.getX() - centre.x, m.getZ() - centre.z}).toList();
        Vec3 way = target.getKnownMovement();
        double[] at = GormRain.next(target.getX() - centre.x, target.getZ() - centre.z, way.x, way.z, taken, ground, random::nextFloat);
        if (at == null) {
            return;
        }
        Vec3 to = floor(level, new Vec3(at[0] + centre.x, target.getY(), at[1] + centre.z));
        GormBlows blows = gorm().blows();
        FloorMark mark = FloorMark.burning(this, FloorMark.Kind.SLAG, MarkShape.disc(GormRain.RADIUS), to, 0, GormRain.FALL,
                GormRain.EMBERS, blows.ball(), blows.embers()).thrownFrom(mouth());
        if (level.addFreshEntity(mark)) {
            marks.add(mark);
        }
        say(SoundEvents.FIRECHARGE_USE, 1.2F, 0.5F + random.nextFloat() * 0.15F);
        Vec3 from = mouth();
        level.sendParticles(ParticleTypes.LAVA, from.x, from.y, from.z, 6, 0.2, 0.1, 0.2, 0);
    }

    /** The broken crucible on his back, where the slag comes out of. */
    private Vec3 mouth() {
        return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(-0.8)).add(0, 3.4, 0);
    }

    /** What is under that place: the floor of the hall, or whatever somebody has climbed onto. */
    private static Vec3 floor(ServerLevel level, Vec3 at) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(at.x, at.y + 0.1, at.z).mutable();
        for (int i = 0; i < UP_TO; i++) {
            pos.move(0, -1, 0);
            double top = level.getBlockState(pos).getCollisionShape(level, pos).max(Direction.Axis.Y);
            if (top > 0) {
                return new Vec3(at.x, pos.getY() + Math.min(1, top), at.z);
            }
        }
        return at;
    }

    private void clearFloor() {
        balls = 0;
        marks.forEach(Entity::discard);
        marks.clear();
    }

    // What is done to him.

    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        way = kind == BlowKind.CRITICAL ? GormCrust.Way.CRITICAL : kind == BlowKind.PLUNGE ? GormCrust.Way.PLUNGE : GormCrust.Way.PLAIN;
        wayAt = tickCount;
        return super.onBlow(attacker, kind, weapon, hit);
    }

    /** Only his own weight brings him to his knees; a parry in the moment of the blow throws his arm back. */
    @Override
    public int onStagger(int ticks) {
        if (yields) {
            return ticks;
        }
        Strikes strikes = Strikes.of(this);
        boolean parried = strikes.busy() && strikes.phase() == StrikePhase.ACTIVE && strikes.blow().parryable();
        return parried ? Math.min(ticks, THROWN_BACK) : 0;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING) || source.is(DamageTypes.DROWN)
                || source.is(DamageTypeTags.IS_FALL) || super.isInvulnerableTo(source);
    }

    /** From outside the hall nobody does him any harm: he would have nothing to answer with. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && source.getEntity() != null
                && !within(source.getEntity().position())) {
            clang(source);
            return false;
        }
        return super.hurt(source, amount);
    }

    private float share(DamageSource source) {
        Entity thing = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        boolean behind = false;
        if (thing != null) {
            Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
            double x = thing.getX() - getX();
            double z = thing.getZ() - getZ();
            behind = GormCrust.behind(x * ahead.x + z * ahead.z, x * ahead.z - z * ahead.x);
        }
        return GormCrust.share(tuning(), open(), wayAt == tickCount ? way : GormCrust.Way.PLAIN, behind);
    }

    /** After armour and everything else, so that no weapon and no enchantment goes around his crust. */
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            super.actuallyHurt(source, amount);
            return;
        }
        float before = getHealth();
        float share = share(source);
        // Measured from full health: the last drops of it would hide how hard the blow was.
        setHealth(getMaxHealth());
        super.actuallyHurt(source, amount);
        float taken = Math.min(tuning().mostPerHit(), (getMaxHealth() - getHealth()) * share);
        setHealth(before - Math.max(0, taken));
        if (share < STOPPED) {
            clang(source);
        } else if (level() instanceof ServerLevel level) {
            Vec3 at = facing(source);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, open() ? 6 : 3, 0.2, 0.2, 0.2, 0);
        }
    }

    private Vec3 facing(DamageSource source) {
        Vec3 from = source.getSourcePosition();
        Vec3 middle = position().add(0, 1.6, 0);
        return from == null ? middle : middle.add(from.subtract(middle).multiply(1, 0, 1).normalize().scale(1.1));
    }

    /** Iron on slag: whoever strikes there hears that it is of no use. */
    private void clang(DamageSource source) {
        if (level() instanceof ServerLevel level && level.getGameTime() - clangAt >= 4) {
            clangAt = level.getGameTime();
            Vec3 at = facing(source);
            level.sendParticles(CombatParticles.SPARK.get(), at.x, at.y, at.z, 6, 0.1, 0.2, 0.1, 0.16);
            say(SoundEvents.ANVIL_PLACE, 0.5F, 1.5F);
        }
    }

    /** A shorter flash of red than others, and no stumble: he fills the view, and his blows have to be read. */
    @Override
    public void handleDamageEvent(DamageSource source) {
        float pace = walkAnimation.speed();
        super.handleDamageEvent(source);
        walkAnimation.setSpeed(pace);
        hurtDuration = hurtTime = 3;
    }

    // The end.

    /** {@link Vigil} does it, for everybody who was there. */
    @Override
    protected void reward(ServerPlayer winner) {
    }

    @Override
    protected void onDefeat(ServerLevel level, @Nullable ServerPlayer winner) {
        clearFloor();
        roar(0.4F);
        Vigil.fallen(level, this, arena, EmberSource.GORM, Seal.GORM, "anvilbreaker", winner);
    }

    /** He goes down slowly, the fire goes out and what is left falls apart. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level) || isRemoved()) {
            return;
        }
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (deathTime == 26) {
            dust(level, position(), 60, 1.4);
            say(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.4F, 0.45F);
            MomentPayload.shake(level, position(), 0.8F);
        } else if (deathTime > 26 && deathTime % 9 == 0) {
            say(SoundEvents.LAVA_EXTINGUISH, 1, 0.6F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 10, 0.7, 0.6, 0.7, 0.02);
        }
        if (deathTime >= DEATH_TICKS) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()),
                    getX(), getY() + 0.9, getZ(), 160, 0.8, 0.6, 0.8, 0.15);
            level.sendParticles(ProgressRegistry.EMBER.get(), getX(), getY() + 1, getZ(), 50, 0.7, 0.7, 0.7, 0.1);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.6, getZ(), 10, 0.8, 0.3, 0.8, 0.02);
            say(SoundEvents.NETHERITE_BLOCK_BREAK, 2.4F, 0.4F);
            say(SoundEvents.DEEPSLATE_BREAK, 2.4F, 0.4F);
            remove(RemovalReason.KILLED);
        }
    }

    // How he lives in the world.

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /** Nobody is trapped against a wall by his body alone. */
    @Override
    protected void pushEntities() {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (arena != null) {
            Arena.CODEC.encodeStart(NbtOps.INSTANCE, arena).result().ifPresent(t -> tag.put("Arena", t));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Arena")) {
            Arena.CODEC.parse(NbtOps.INSTANCE, tag.get("Arena")).result().ifPresent(this::take);
        }
    }

    /** His arms reach further than what can be struck of him. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.5);
    }

    // How he sounds.

    private void say(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + 1, getZ(), sound, getSoundSource(), volume, pitch);
    }

    private void roar(float pitch) {
        say(SoundEvents.RAVAGER_ROAR, 3, pitch);
        say(SoundEvents.IRON_GOLEM_DEATH, 2, pitch);
    }

    private static void dust(ServerLevel level, Vec3 at, int count, double wide) {
        BlockPos under = BlockPos.containing(at.x, at.y - 0.2, at.z);
        BlockState floor = level.getBlockState(under);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor.isAir() ? Blocks.DEEPSLATE.defaultBlockState() : floor),
                at.x, at.y + 0.1, at.z, count, wide, 0.1, wide, 0.15);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.1, at.z, count / 12, wide, 0.05, wide, 0.01);
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return switch (blow.id()) {
            case GormBlows.STOMP, GormBlows.STOMP_AGAIN -> SoundEvents.IRON_GOLEM_REPAIR;
            case GormBlows.SWEEP, GormBlows.SWEEP_BACK -> SoundEvents.PISTON_EXTEND;
            case GormBlows.RAIN -> SoundEvents.BLASTFURNACE_FIRE_CRACKLE;
            case GormBlows.CHARGE -> SoundEvents.RAVAGER_ROAR;
            default -> null;
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLASTFURNACE_FIRE_CRACKLE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return share(source) < STOPPED ? SoundEvents.IRON_GOLEM_DAMAGE : SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 1.6F;
    }

    @Override
    public float getVoicePitch() {
        return 0.45F + random.nextFloat() * 0.1F;
    }

    /** The floor answers each of his steps. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        say(SoundEvents.IRON_GOLEM_STEP, 1.4F, 0.45F);
        say(SoundEvents.DEEPSLATE_BRICKS_STEP, 1.6F, 0.5F);
        if (level() instanceof ServerLevel level) {
            dust(level, position(), 12, 0.6);
            MomentPayload.shake(level, position(), 0.12F);
        }
    }

    /** Longer steps than Minecraft gives to whoever has his legs. */
    @Override
    protected float nextStep() {
        return moveDist + 1.6F;
    }
}
