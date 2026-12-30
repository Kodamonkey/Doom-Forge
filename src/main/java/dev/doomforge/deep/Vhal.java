package dev.doomforge.deep;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.DeepConfig;
import dev.doomforge.deep.core.ChannelClock;
import dev.doomforge.deep.core.EndingScript;
import dev.doomforge.deep.core.MarkShape;
import dev.doomforge.deep.core.VhalBlows;
import dev.doomforge.deep.core.VhalMind;
import dev.doomforge.deep.core.VhalPhase;
import dev.doomforge.deep.core.VhalPose;
import dev.doomforge.deep.core.VhalPoser;
import dev.doomforge.deep.core.VhalPosture;
import dev.doomforge.deep.core.VhalStages;
import dev.doomforge.deep.core.VhalStages.Stage;
import dev.doomforge.deep.core.VhalTuning;
import dev.doomforge.deep.core.VhalWounds;
import dev.doomforge.deep.net.MomentPayload;
import dev.doomforge.foe.GroundWave;
import dev.doomforge.foe.MakesBlows;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.Turns;
import dev.doomforge.foe.core.Attack;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowPower;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.foe.core.StrikePhase;
import dev.doomforge.foe.core.WaveRing;
import dev.doomforge.mobility.QuickFeet;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.sorcery.ArcaneBolt;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * The last smith. His rules are in {@code deep.core}; this is his body: it asks the mind what to do, strikes through the
 * shared {@link Strikes} and answers to blows. He fights the same anywhere, but only the hall has an ending. Never
 * saved: a fight that nobody finishes has not happened.
 */
public final class Vhal extends Monster implements MakesBlows, ReactsToBlows {
    /** 4.2 blocks a second. */
    static final double SPEED = 0.3;
    /** 5.4 with the blade. */
    private static final double BLADE_SPEED = 0.386;
    private static final int GIVE_UP = 40;
    /** What somebody pushed along the floor keeps of their speed each tick. */
    private static final double SLIDE = 0.546;
    /** He sees those who fight him this far from the middle of his floor. */
    private static final double FIELD = 40;
    private static final int CINDERLINGS_AT = 160;
    private static final ResourceLocation CINDERLING = ResourceLocation.fromNamespaceAndPath("doomforge", "cinderling");

    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(Vhal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Vhal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ECHO = SynchedEntityData.defineId(Vhal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GUARD = SynchedEntityData.defineId(Vhal.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> POSTURE = SynchedEntityData.defineId(Vhal.class, EntityDataSerializers.FLOAT);

    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final VhalStages stages = new VhalStages();
    private final ChannelClock channels = new ChannelClock();
    private final List<FloorMark> marks = new ArrayList<>();
    private final Random dice = new Random();
    private VhalTuning tuning = DeepConfig.vhal();
    private VhalPosture posture = new VhalPosture(tuning.posture());
    private VhalBlows blows = new VhalBlows(1);
    private VhalMind mind = new VhalMind(blows, dice);
    private double toughness = 1;

    /** The middle of the floor he burns, and where he stands when nobody bothers him. */
    @Nullable
    private Vec3 centre;
    private Vec3 post = Vec3.ZERO;
    private float postYaw;
    private Vec3 leapFrom = Vec3.ZERO;
    private int alone;
    private int inPhase;
    private boolean helped;
    private boolean changesMind;
    private int lastImpactAt;
    private boolean obeys;
    /** He gives way to this stagger, and to no other. */
    private boolean yielding;
    private int helplessUntil;
    private int brokenUntil;
    /** Whom the blow under way is for: a parry makes {@link Strikes} forget it before the blow is over. */
    @Nullable
    private LivingEntity aim;
    /** One more step and there is no floor. */
    private boolean atEdge;
    @Nullable
    private Player lastToHurt;
    @Nullable
    private DamageSource deathBlow;

    /** Client: when the stage it is showing began, in ticks of this body. */
    private int stageShownAt;
    private int guardShownAt;
    /** Client: how his body is now, kept from one frame to the next. */
    public final Look look = new Look();

    /** What the model remembers of him. */
    public static final class Look {
        public final VhalPose shown = new VhalPose();
        public final VhalPose before = new VhalPose();
        @Nullable
        public Object move;
        public float since = -100;
        public boolean known;
    }

    public Vhal(EntityType<? extends Vhal> type, Level level) {
        super(type, level);
        moveControl = new Feet(this);
        xpReward = 500;
        setPersistenceRequired();
        bar.setVisible(false);
    }

    /** Puts him at his anvil, asleep. {@code echo} is how many times he has been beaten. */
    static Vhal place(ServerLevel level, Vec3 centre, Vec3 post, float yaw, int echo) {
        Vhal vhal = new Vhal(DeepRegistry.VHAL.get(), level);
        vhal.moveTo(post.x, post.y, post.z, yaw, 0);
        vhal.yBodyRot = vhal.yHeadRot = yaw;
        vhal.settle(centre, post, yaw);
        vhal.setEcho(echo);
        vhal.finalizeSpawn(level, level.getCurrentDifficultyAt(vhal.blockPosition()), MobSpawnType.EVENT, null);
        level.addFreshEntity(vhal);
        return vhal;
    }

    private void settle(Vec3 newCentre, Vec3 newPost, float yaw) {
        centre = newCentre;
        post = newPost;
        postYaw = yaw;
        tuning = DeepConfig.vhal();
        posture = new VhalPosture(tuning.posture());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(tuning.health());
        getAttribute(Attributes.ARMOR).setBaseValue(tuning.armor());
        setEcho(echo());
        setHealth(getMaxHealth());
    }

    private void setEcho(int echo) {
        entityData.set(ECHO, echo);
        toughness = DeepConfig.echo().health(echo);
        blows = new VhalBlows(DeepConfig.echo().harm(echo) * tuning.harm());
        mind = new VhalMind(blows, dice);
        bar.setName(getDisplayName());
    }

    @Override
    public FoeRank rank() {
        return FoeRank.GUARDIAN;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STAGE, 0).define(PHASE, 0).define(ECHO, 0).define(GUARD, false).define(POSTURE, 1F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == STAGE) {
            stageShownAt = tickCount;
        } else if (key == GUARD) {
            guardShownAt = tickCount;
        }
    }

    // What everybody sees.

    public Stage stage() {
        return Stage.values()[Mth.clamp(entityData.get(STAGE), 0, Stage.values().length - 1)];
    }

    public VhalPhase phase() {
        return VhalPhase.values()[Mth.clamp(entityData.get(PHASE), 0, VhalPhase.values().length - 1)];
    }

    /** Ticks since his stage began, on this side. */
    public float inStage(float partialTick) {
        return (level().isClientSide ? tickCount - stageShownAt : stages.elapsed()) + partialTick;
    }

    public float inGuard(float partialTick) {
        return tickCount - guardShownAt + partialTick;
    }

    public boolean guards() {
        return entityData.get(GUARD);
    }

    /** From 0, about to break, to 1. */
    public float posture() {
        return entityData.get(POSTURE);
    }

    /** How many times he had been beaten when this fight began. */
    public int echo() {
        return entityData.get(ECHO);
    }

    @Override
    protected Component getTypeName() {
        return echo() > 0 ? Component.translatable("entity.doomforge.vhal.echo") : super.getTypeName();
    }

    /** Awake and on his feet. */
    boolean awake() {
        return stages.stage() != Stage.ASLEEP;
    }

    public boolean fighting() {
        return isAlive() && stages.stage() == Stage.FIGHTING;
    }

    boolean fallen() {
        return stages.stage() == Stage.FALLING;
    }

    /** For the tests: starts this attack now, if he can. */
    public boolean perform(Attack attack, LivingEntity target) {
        setTarget(target);
        lastImpactAt = tickCount + attack.lastImpact();
        return Strikes.of(this).start(attack, target);
    }

    /** For the tests: the Judgement has been given, and now he can fall. */
    public void endJudgement() {
        stages.judge();
        Strikes.of(this).cut();
    }

    public VhalBlows blows() {
        return blows;
    }

    /** For the tests: he stands there and only does what he is told. */
    public void obey(boolean on) {
        obeys = on;
    }

    // His mind.

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        if (centre == null) {
            settle(position(), position(), getYRot());
        }
        List<ServerPlayer> rivals = rivals(level);
        Stage stage = stages.stage();
        if (stage != Stage.ASLEEP && stage != Stage.FALLING) {
            alone = rivals.isEmpty() ? alone + 1 : 0;
            if (alone > GIVE_UP) {
                goBackToSleep(level);
            }
        }
        switch (stages.tick(getHealth() / getMaxHealth())) {
            case FIGHT -> {
                inPhase = 0;
                mind.onAttackOver(stages.phase(), false); // A moment to look at each other.
            }
            case CHANGE -> beginChange(level);
            case CHANGED -> endChange();
            case NONE -> { }
        }
        switch (stages.stage()) {
            case ASLEEP -> sleep(level, rivals);
            case WAKING -> waking(level);
            case FIGHTING -> fight(level, rivals);
            case CHANGING -> change(level);
            case FALLING -> falling(level);
        }
        if (Hall.is(level)) {
            stayInHall(level);
        }
        entityData.set(STAGE, stages.stage().ordinal());
        entityData.set(PHASE, stages.phase().ordinal());
        entityData.set(GUARD, stages.stage() == Stage.FIGHTING && mind.guarding() && !Strikes.of(this).busy());
        entityData.set(POSTURE, posture.share());
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        bar.setVisible(stages.stage() != Stage.ASLEEP);
    }

    /** The border is open at the gate, and beyond it there is only lava. No run of his goes over the edge. */
    private void stayInHall(ServerLevel level) {
        if (!Hall.holds(position())) {
            // Whatever has thrown him out, nobody has to fight somebody they cannot reach.
            Strikes.of(this).cut();
            Vec3 to = awake() ? Hall.backFrom(position()) : post;
            moveTo(to.x, to.y, to.z, getYRot(), 0);
            setDeltaMovement(Vec3.ZERO);
            slam(level, to, 0.6F);
        }
        atEdge = !Hall.bears(position().add(getDeltaMovement()));
        if (atEdge) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (atEdge && !level().isClientSide) {
            horizontalCollision = true; // The edge ends a charge like a wall.
        } else if (horizontalCollision && !level().isClientSide && Hall.is(level()) && Strikes.of(this).phase() == StrikePhase.ACTIVE
                && Hall.scrapesRim(position(), Vec3.directionFromRotation(0, getYRot()))) {
            horizontalCollision = false; // The border beside him does not.
        }
    }

    /** Alive, playing and near his floor. */
    private List<ServerPlayer> rivals(ServerLevel level) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return List.of();
        }
        return level.getPlayers(p -> p.isAlive() && !p.isCreative() && !p.isSpectator()
                && p.position().distanceToSqr(centre) < FIELD * FIELD);
    }

    private void goBackToSleep(ServerLevel level) {
        Strikes.of(this).cut();
        clearFloor(level);
        channels.cool();
        Hall.heat(level, -1, HallBlock.COLD);
        stages.reset();
        mind.reset();
        posture.fill();
        helped = false;
        setTarget(null);
        getNavigation().stop();
        setHealth(getMaxHealth());
        setNoGravity(false);
        moveTo(post.x, post.y, post.z, postYaw, 0);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED);
    }

    private void sleep(ServerLevel level, List<ServerPlayer> rivals) {
        hold(postYaw);
        if (level.getGameTime() % VhalPoser.BEAT == VhalPoser.BEAT_LANDS) {
            clang(level, 1.1F, 0.62F + dice.nextFloat() * 0.06F, 8);
        }
        for (ServerPlayer rival : rivals) {
            if (rival.distanceTo(this) < tuning.wakeWithin() && hasLineOfSight(rival)) {
                wake();
                return;
            }
        }
    }

    private void wake() {
        stages.wake();
        alone = 0;
        DeepHall.onWoken(this);
    }

    /** He looks up from the anvil, and then he turns. */
    private void waking(ServerLevel level) {
        hold(stages.elapsed() < 12 ? postYaw : towardsNearest(level, 9));
        if (stages.elapsed() == VhalPoser.ROAR) {
            roar(level, 0.6F);
            MomentPayload.name(level, this);
        }
    }

    private void fight(ServerLevel level, List<ServerPlayer> rivals) {
        inPhase++;
        posture.tick();
        marks.removeIf(Entity::isRemoved);
        for (ServerPlayer rival : rivals) {
            Turns.claim(this, rival);
        }
        ServerPlayer target = chosen(rivals);
        setTarget(target);
        Strikes strikes = Strikes.of(this);
        tickChannels(level, strikes);
        if (stages.phase() == VhalPhase.LIT_FORGE && !helped && inPhase == CINDERLINGS_AT) {
            callHelp(level);
        }
        if (target == null || Stagger.active(this) || strikes.busy()) {
            getNavigation().stop();
            return;
        }
        if (obeys) {
            hold(getYRot());
            return;
        }
        if (!hasLineOfSight(target)) {
            walk(VhalMind.Walk.CLOSE_IN, target);
            return;
        }
        VhalMind.Order order = mind.think(stages.phase(), new VhalMind.Sight(flat(target), swings(target), drinks(target),
                inFront(target), strikes.ready(), channels.untilFire(),
                stages.judgementDue(getHealth() / getMaxHealth()),
                Hall.anvilBars(position(), target.position(), getBbWidth() / 2)));
        if (order.attack() == null) {
            walk(order.walk(), target);
        } else if (strikes.start(across(target) ? VhalBlows.over(order.attack()) : order.attack(), target)) {
            lastImpactAt = tickCount + order.attack().lastImpact();
            getNavigation().stop();
            if (order.move() == VhalMind.Move.JUDGEMENT) {
                stages.judge();
            }
        }
    }

    /** Whoever he is after stays so until his attack ends; then it may be somebody else's turn. */
    @Nullable
    private ServerPlayer chosen(List<ServerPlayer> rivals) {
        if (rivals.isEmpty()) {
            return null;
        }
        if (getTarget() instanceof ServerPlayer now && rivals.contains(now) && !changesMind) {
            return now;
        }
        changesMind = false;
        ServerPlayer best = null;
        double nearest = Double.MAX_VALUE;
        for (ServerPlayer rival : rivals) {
            double far = flat(rival) * (0.6 + dice.nextDouble() * 0.8);
            if (far < nearest) {
                nearest = far;
                best = rival;
            }
        }
        return best;
    }

    /** Nobody hides behind his own anvil: he strikes over it. */
    @Override
    public boolean hasLineOfSight(Entity other) {
        return Hall.is(level()) && stages.stage() == Stage.FIGHTING || super.hasLineOfSight(other);
    }

    /** Something solid stands in the way of his feet: here, only his anvil does. */
    private boolean across(Entity other) {
        return level().clip(new ClipContext(position().add(0, 0.5, 0), other.position().add(0, 0.5, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS;
    }

    private double flat(Entity other) {
        return Math.hypot(other.getX() - getX(), other.getZ() - getZ());
    }

    private static boolean swings(ServerPlayer player) {
        return player.swinging || CombatAttachments.data(player).striking();
    }

    private static boolean drinks(ServerPlayer player) {
        UseAnim with = player.isUsingItem() ? player.getUseItem().getUseAnimation() : UseAnim.NONE;
        return with == UseAnim.DRINK || with == UseAnim.EAT;
    }

    private boolean inFront(Entity other) {
        Vec3 to = other.position().subtract(position());
        return Math.abs(Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90 - yBodyRot)) < 60;
    }

    @Override
    public double pace() {
        return QuickFeet.pace();
    }

    private void walk(VhalMind.Walk how, ServerPlayer target) {
        getLookControl().setLookAt(target, 30, 30);
        if (how == VhalMind.Walk.CLOSE_IN) {
            if (flat(target) < 2.3) {
                getNavigation().stop();
                turnTo(target);
            } else if (tickCount % 5 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(target, Math.sqrt(pace())); // Minecraft squares it on the way.
            }
            return;
        }
        getNavigation().stop();
        turnTo(target);
        switch (how) {
            case CIRCLE -> ((Feet) moveControl).sideways(0.05F, mind.way(), 0.55 * pace());
            case BACK -> ((Feet) moveControl).sideways(-1, 0, 0.55 * pace());
            default -> { }
        }
    }

    /** The way he looks after turning that much towards whoever is nearest. */
    private float towardsNearest(ServerLevel level, float most) {
        ServerPlayer nearest = null;
        for (ServerPlayer rival : rivals(level)) {
            nearest = nearest == null || flat(rival) < flat(nearest) ? rival : nearest;
        }
        return nearest == null ? getYRot() : Mth.approachDegrees(getYRot(),
                (float) (Mth.atan2(nearest.getZ() - getZ(), nearest.getX() - getX()) * Mth.RAD_TO_DEG) - 90, most);
    }

    private void turnTo(Entity target) {
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        if (dx * dx + dz * dz > 0.01) {
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 18));
            yBodyRot = getYRot();
        }
    }

    private void hold(float yaw) {
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
    }

    // Between two phases.

    private void beginChange(ServerLevel level) {
        Strikes.of(this).cut();
        clearFloor(level);
        channels.cool();
        posture.fill();
        mind.reset();
        leapFrom = position();
        getNavigation().stop();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STUNNED, getSoundSource(), 1.6F, 0.6F);
    }

    /** In one leap back to his anvil. Then, on the metal, three blows or both hands. */
    private void change(ServerLevel level) {
        int t = stages.elapsed();
        setNoGravity(t < VhalPoser.LEAP);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        float yaw = postYaw;
        if (t <= VhalPoser.LEAP) {
            double share = t / (double) VhalPoser.LEAP;
            double height = 4 * share * (1 - share) * Math.max(2, leapFrom.distanceTo(post) * 0.22);
            Vec3 at = leapFrom.lerp(post, share).add(0, height, 0);
            setPos(at.x, at.y, at.z);
            yaw = Mth.approachDegrees(getYRot(), postYaw, 30);
            if (t == VhalPoser.LEAP) {
                slam(level, position(), 1);
            }
        }
        boolean done = t > (stages.phase() == VhalPhase.HAMMER ? VhalPoser.STRIKES_ANVIL[VhalPoser.STRIKES_ANVIL.length - 1] + 2
                : VhalPoser.BLADE_OUT);
        if (done) {
            yaw = towardsNearest(level, 9);
        }
        setYRot(yaw);
        yBodyRot = yHeadRot = yaw;
        if (stages.phase() == VhalPhase.HAMMER) {
            for (int i = 0; i < VhalPoser.STRIKES_ANVIL.length; i++) {
                if (t == VhalPoser.STRIKES_ANVIL[i]) {
                    clang(level, 2.2F, 0.5F + i * 0.08F, 30);
                    if (i == VhalPoser.STRIKES_ANVIL.length - 1) {
                        Hall.heat(level, -1, HallBlock.RUNNING);
                        Hall.stoke(level, HallBlock.RUNNING);
                        roar(level, 0.55F);
                        level.playSound(null, getX(), getY(), getZ(), SoundEvents.BLAZE_SHOOT, getSoundSource(), 3, 0.4F);
                    }
                }
            }
        } else if (t == VhalPoser.DROPS_HAMMER) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, getSoundSource(), 1.5F, 0.5F);
        } else if (t == VhalPoser.BLADE_OUT) {
            Vec3 at = ahead(2.4).add(0, 2.2, 0);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 30, 0.8, 0.3, 0.8, 0);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THUNDER.value(), getSoundSource(), 1.4F, 0.7F);
            roar(level, 0.75F);
        } else if (t > VhalPoser.GRIPS_BLADE && t < VhalPoser.BLADE_OUT && t % 4 == 0) {
            Vec3 at = ahead(2.4).add(0, 2.1, 0);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 4, 0.5, 0.1, 0.5, 0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GRINDSTONE_USE, getSoundSource(), 1, 0.5F + 0.02F * t);
        }
    }

    private void endChange() {
        inPhase = 0;
        mind.onAttackOver(stages.phase(), false);
        if (stages.phase() == VhalPhase.LIT_FORGE) {
            channels.light();
        } else {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(BLADE_SPEED);
        }
    }

    // The floor.

    private void tickChannels(ServerLevel level, Strikes strikes) {
        int pending = strikes.busy() ? lastImpactAt - tickCount : 0;
        for (FloorMark mark : marks) {
            pending = Math.max(pending, mark.pending());
        }
        if (!channels.tick(pending <= ChannelClock.WARN - VhalMind.FIRE_CLEARANCE, dice)) {
            return;
        }
        switch (channels.stage()) {
            case WARN -> {
                Hall.heat(level, channels.third(), HallBlock.WARNING);
                add(level, FloorMark.burning(this, FloorMark.Kind.CHANNELS, MarkShape.third(channels.third()), centre, 0,
                        ChannelClock.WARN, ChannelClock.BURN, fire(), fire()));
                level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.RESPAWN_ANCHOR_CHARGE, getSoundSource(), 3, 0.5F);
            }
            case BURN -> Hall.heat(level, channels.third(), HallBlock.BURNING);
            case REST, COLD -> Hall.heat(level, -1, HallBlock.RUNNING);
        }
    }

    /** What burns on the floor is neither guarded nor parried: one gets off it, over it, or dashes through. */
    private Blow fire() {
        return ground("vhal_fire", blows.fireDamage());
    }

    private static Blow ground(String id, float damage) {
        return Blow.of(id, 1, 0, 1).shape(BlowShape.none()).power(BlowPower.UNSTOPPABLE).damage(damage);
    }

    private void add(ServerLevel level, FloorMark mark) {
        if (level.addFreshEntity(mark)) {
            marks.add(mark);
        }
    }

    /** A line of fire that runs ahead from there. */
    private void split(ServerLevel level, Vec3 from) {
        add(level, FloorMark.burning(this, FloorMark.Kind.FIRE, MarkShape.strip(VhalBlows.FIRE_LENGTH, VhalBlows.FIRE_WIDTH),
                onFloor(from), getYRot(), VhalBlows.FIRE_WARN, VhalBlows.FIRE_TICKS, fire(), fire()));
    }

    private Vec3 onFloor(Vec3 at) {
        return new Vec3(at.x, Hall.is(level()) ? centre.y : getY(), at.z);
    }

    private void clearFloor(ServerLevel level) {
        marks.forEach(Entity::discard);
        marks.clear();
        if (stages.phase() != VhalPhase.HAMMER || stages.stage() == Stage.CHANGING) {
            Hall.heat(level, -1, HallBlock.RUNNING);
        }
    }

    private void callHelp(ServerLevel level) {
        helped = true;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(CINDERLING).orElse(null);
        if (type == null) {
            return;
        }
        for (int side : new int[] {-1, 1}) {
            Entity help = type.create(level);
            if (!(help instanceof Mob mob)) {
                return;
            }
            Vec3 at = centre.add(side * 9, 0, -3);
            mob.moveTo(at.x, at.y, at.z, postYaw, 0);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            mob.setTarget(getTarget());
            level.addFreshEntity(mob);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.5, at.z, 16, 0.4, 0.3, 0.4, 0);
        }
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.BLAZE_AMBIENT, getSoundSource(), 2, 0.5F);
    }

    // His blows.

    @Override
    public void onBlowTick(Blow blow, int elapsed) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        boolean runs = blow.lunge().charges() && elapsed >= blow.windup() && elapsed < blow.windup() + blow.active();
        if (runs && elapsed % 2 == 0) {
            ParticleOptions trail = blow.id().equals(VhalBlows.STEP) ? ParticleTypes.WITCH : ParticleTypes.CAMPFIRE_COSY_SMOKE;
            level.sendParticles(trail, getX(), getY() + 0.8, getZ(), 6, 0.5, 0.7, 0.5, 0.01);
            if (blow.id().equals(VhalBlows.CHARGE)) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STEP, getSoundSource(), 2, 0.6F);
            }
        }
        if (blow.id().equals(VhalBlows.JUDGEMENT) && elapsed <= blow.windup() && elapsed % 10 == 1) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.RESPAWN_ANCHOR_CHARGE, getSoundSource(), 3, 0.5F + elapsed * 0.02F);
        }
    }

    @Override
    public void onBlowStart(Blow blow) {
        aim = Strikes.of(this).target();
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        ServerLevel level = (ServerLevel) level();
        if (!Stagger.active(this)) {
            strikeFloor(level, blow); // A parry turns it back before it gets there.
        }
        if (VhalBlows.leavesEcho(stages.phase(), blow, Strikes.of(this).index()) && aim != null && tickCount >= brokenUntil) {
            VhalShadow.cast(this, blows.echo(blow), aim);
            // One push, and the floor stops him in the right place.
            setDeltaMovement(Vec3.directionFromRotation(0, getYRot()).scale(-VhalBlows.ECHO_BACK * (1 - SLIDE))
                    .add(0, getDeltaMovement().y, 0));
        }
    }

    private void strikeFloor(ServerLevel level, Blow blow) {
        boolean lit = stages.phase() == VhalPhase.LIT_FORGE;
        switch (blow.id()) {
            case VhalBlows.ANVIL -> {
                Vec3 at = onFloor(ahead(VhalBlows.HAMMER_REACH));
                slam(level, at, 1);
                GroundWave.start(level, this, at, new WaveRing(VhalBlows.WAVE_REACH, VhalBlows.WAVE_SPEED), this::shock);
                if (lit) {
                    split(level, at);
                }
            }
            case VhalBlows.SWEEP_BACK -> {
                if (lit) {
                    split(level, position());
                }
            }
            case VhalBlows.SLAG -> throwSlag(level);
            case VhalBlows.JUDGEMENT -> {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_THUNDER.value(), getSoundSource(), 3, 0.6F);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 3, 0.4F);
            }
            default -> { }
        }
    }

    private void shock(LivingEntity caught) {
        if (caught instanceof Player) {
            Strikes.harm(this, blows.wave().power(BlowPower.UNSTOPPABLE), caught);
        }
    }

    /** One to each of those who fight him, and what is left around the first. */
    private void throwSlag(ServerLevel level) {
        List<ServerPlayer> rivals = rivals(level);
        Vec3 hand = position().add(Vec3.directionFromRotation(0, getYRot() + 40).scale(1.2)).add(0, 2.6, 0);
        LivingEntity first = Strikes.of(this).target();
        for (int i = 0; i < VhalBlows.SLAG_BALLS; i++) {
            LivingEntity at = i < rivals.size() ? rivals.get(i) : first;
            if (at == null) {
                return;
            }
            boolean around = i > 0 && i >= rivals.size();
            Vec3 speed = at.getKnownMovement().multiply(1, 0, 1);
            Vec3 to = onFloor(at.position().add(around ? speed.scale(14 * i).add(dice.nextGaussian() * 1.6, 0, dice.nextGaussian() * 1.6) : Vec3.ZERO));
            if (Hall.is(level) && !Hall.holds(to)) {
                to = Hall.backFrom(to);
            }
            int fall = VhalBlows.SLAG_FALL + i * VhalBlows.SLAG_APART;
            add(level, FloorMark.burning(this, FloorMark.Kind.SLAG, MarkShape.disc(VhalBlows.SLAG_RADIUS), to, 0, fall,
                    VhalBlows.EMBERS_TICKS, ground("vhal_slag_ball", blows.slagDamage()), fire()).thrownFrom(hand));
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, getSoundSource(), 1.6F, 0.5F);
    }

    @Override
    public void onBlowsOver(boolean cut) {
        mind.onAttackOver(stages.phase(), cut);
        changesMind = true;
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    @Nullable
    @Override
    public SoundEvent blowSound(Blow blow) {
        return switch (blow.id()) {
            case VhalBlows.CHARGE -> SoundEvents.RAVAGER_ROAR;
            case VhalBlows.ANVIL -> SoundEvents.IRON_GOLEM_REPAIR;
            case VhalBlows.SLAG -> SoundEvents.FIRE_AMBIENT;
            case VhalBlows.JUDGEMENT -> SoundEvents.WARDEN_SONIC_CHARGE;
            case VhalBlows.STEP -> SoundEvents.ILLUSIONER_PREPARE_MIRROR;
            default -> null;
        };
    }

    // What is done to him.

    /** Only what breaks him, or a parry in the very moment of a blow. */
    @Override
    public int onStagger(int ticks) {
        if (!fighting()) {
            return 0;
        }
        Strikes strikes = Strikes.of(this);
        boolean parried = strikes.busy() && strikes.phase() == StrikePhase.ACTIVE && strikes.blow().parryable();
        if (!yielding && !parried) {
            return 0;
        }
        if (!yielding) {
            // A parry never gives less time than letting the blow go by.
            ticks = Math.max(ticks, strikes.blow().recovery());
        }
        helplessUntil = tickCount + ticks;
        return ticks;
    }

    @Override
    public void onParried(ServerPlayer by) {
        if (posture.parried(CombatAttachments.data(by).guard.lastParry())) {
            breakPosture();
        }
    }

    @Override
    public void onStepped(ServerPlayer by, float taken) {
        if (posture.take(taken)) {
            breakPosture();
        }
    }

    private void breakPosture() {
        brokenUntil = tickCount + VhalPosture.BROKEN_TICKS;
        yielding = true;
        Stagger.apply(this, VhalPosture.BROKEN_TICKS);
        yielding = false;
        Stagger.open(this);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_DESTROY, getSoundSource(), 1.6F, 0.6F);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_STUNNED, getSoundSource(), 1.6F, 0.7F);
    }

    /** He rests after an attack, with the furnace of his chest open, or cannot help it. */
    private boolean open() {
        Strikes strikes = Strikes.of(this);
        return helpless() || strikes.busy() && strikes.phase() == StrikePhase.RECOVERY && strikes.blow().recovery() >= 14;
    }

    private boolean helpless() {
        return Stagger.active(this) && tickCount <= helplessUntil;
    }

    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        if (stages.stage() == Stage.ASLEEP) {
            return BlowResult.LANDS; // It wakes him.
        }
        if (!stages.hurtable()) {
            return BlowResult.BLOCKED;
        }
        boolean guarded = guards() && mind.guarding() && inFront(attacker);
        CombatData.Worth worth = CombatAttachments.data(attacker).worth;
        float cost = worth == null ? VhalPosture.cost(kind, weapon, hit, guarded) : guarded ? worth.toll().covered() : worth.toll().bare();
        if (posture.take(cost)) {
            breakPosture();
            return BlowResult.LANDS;
        }
        if (!guarded || kind == BlowKind.CRITICAL || kind == BlowKind.CONVERGENCE) {
            return BlowResult.LANDS;
        }
        mind.onGuarded();
        return BlowResult.BLOCKED;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || level().isClientSide) {
            return super.hurt(source, amount);
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false;
        }
        if (stages.stage() == Stage.ASLEEP && !player.isCreative() && level().getDifficulty() != Difficulty.PEACEFUL) {
            wake();
            return false;
        }
        if (!stages.hurtable()) {
            return false;
        }
        if (share(source) <= 0) {
            batAway(source);
            return false;
        }
        if (player != lastToHurt) {
            // Two players may strike him at once.
            invulnerableTime = 0;
            lastToHurt = player;
        }
        return super.hurt(source, amount);
    }

    private float share(DamageSource source) {
        Entity by = source.getEntity();
        VhalWounds.Means means = source.is(Tags.DamageTypes.IS_MAGIC) || source.getDirectEntity() instanceof ArcaneBolt
                ? VhalWounds.Means.BOLT : source.getDirectEntity() instanceof Projectile || source.is(DamageTypeTags.IS_PROJECTILE)
                ? VhalWounds.Means.ARROW : VhalWounds.Means.HAND;
        return VhalWounds.share(tuning, open(), helpless(), means, by == null ? 0 : flat(by));
    }

    private void batAway(DamageSource source) {
        if (level() instanceof ServerLevel level) {
            Vec3 at = source.getSourcePosition() == null ? getEyePosition() : getEyePosition().add(
                    source.getSourcePosition().subtract(getEyePosition()).normalize());
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0.3);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, getSoundSource(), 1, 0.6F);
        }
    }

    /**
     * After armour and everything else, so that no weapon and no enchantment goes around it: what is left of the blow is
     * shared out, and it never takes him past a change or past the Judgement.
     */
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
        float taken = Math.min(tuning.mostPerHit(), (getMaxHealth() - getHealth()) * share);
        float left = Math.max((float) (stages.floor() * getMaxHealth()), before - (float) (Math.max(0, taken) / toughness));
        if (left > 0) {
            setHealth(Math.min(before, left));
            return;
        }
        setHealth(1);
        deathBlow = source;
        fall(source);
    }

    private void fall(DamageSource source) {
        ServerLevel level = (ServerLevel) level();
        stages.fall();
        Strikes.of(this).cut();
        clearFloor(level);
        channels.cool();
        setTarget(null);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_DEATH, getSoundSource(), 2.5F, 0.45F);
        DeepHall.onFallen(this);
    }

    /** He goes down on one knee and, little by little, turns to ash. */
    private void falling(ServerLevel level) {
        int t = stages.elapsed();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        getNavigation().stop();
        if (t == 24) {
            slam(level, position(), 0.6F);
        }
        int over = Hall.is(level) ? EndingScript.CRUMBLE : 70;
        if (t > over - 60 && t % 2 == 0) {
            level.sendParticles(ParticleTypes.ASH, getX(), getY(0.5), getZ(), 24, 0.7, 0.8, 0.7, 0);
            level.sendParticles(ProgressRegistry.EMBER.get(), getX(), getY(0.5), getZ(), 4, 0.6, 0.8, 0.6, 0.04);
        }
        if (t >= over) {
            setHealth(0);
            die(deathBlow == null ? damageSources().generic() : deathBlow);
        }
    }

    /** How much of him has turned to ash, from 0 to 1. */
    public float ash(float partialTick) {
        float over = Hall.is(level()) ? EndingScript.CRUMBLE : 70;
        return stage() == Stage.FALLING ? Mth.clamp((inStage(partialTick) - over + 56) / 54, 0, 1) : 0;
    }

    /** He takes so long to turn to ash that the game would forget who beat him. */
    @Override
    protected boolean isAlwaysExperienceDropper() {
        return true;
    }

    @Override
    protected void tickDeath() {
        if (!level().isClientSide && !isRemoved()) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.POOF, getX(), getY(0.4), getZ(), 30, 0.6, 0.7, 0.6, 0.03);
            remove(RemovalReason.KILLED);
        }
    }

    // How it sounds and shakes.

    private Vec3 ahead(double blocks) {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(blocks));
    }

    private void slam(ServerLevel level, Vec3 at, float strength) {
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.2, at.z, (int) (30 * strength), 0.5, 0.1, 0.5, 0.16);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.3, at.z, (int) (12 * strength), 0.8, 0.1, 0.8, 0.03);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, (int) (14 * strength), 0.6, 0.1, 0.6, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, getSoundSource(), 2.4F * strength, 0.7F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, getSoundSource(), 1.2F * strength, 0.5F);
        MomentPayload.shake(level, at, strength);
    }

    /** The hammer on the anvil. */
    private void clang(ServerLevel level, float volume, float pitch, int sparks) {
        Vec3 at = ahead(2.9).add(0, 2.05, 0);
        level.sendParticles(ProgressRegistry.EMBER.get(), at.x, at.y, at.z, sparks, 0.25, 0.05, 0.25, 0.12);
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, sparks / 6, 0.3, 0.05, 0.3, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, getSoundSource(), volume, pitch);
        if (sparks > 20) {
            MomentPayload.shake(level, at, 0.6F);
        }
    }

    private void roar(ServerLevel level, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.RAVAGER_ROAR, getSoundSource(), 3, pitch);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ENDER_DRAGON_GROWL, getSoundSource(), 1.4F, pitch * 0.8F);
        MomentPayload.shake(level, position(), 0.5F);
    }

    /** A shorter flash of red than others, and no stumble: he fills the view, and his blows have to be read. */
    @Override
    public void handleDamageEvent(DamageSource source) {
        float pace = walkAnimation.speed();
        super.handleDamageEvent(source);
        walkAnimation.setSpeed(pace);
        hurtDuration = hurtTime = 3;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return open() ? SoundEvents.BLAZE_HURT : SoundEvents.IRON_GOLEM_DAMAGE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.LAVA_EXTINGUISH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 1.2F, 0.55F);
    }

    @Override
    public float getVoicePitch() {
        return 0.55F + dice.nextFloat() * 0.08F;
    }

    // What the world cannot do to him.

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    /** Steps to the side and back without taking his eyes off them. */
    private static final class Feet extends MoveControl {
        Feet(Mob mob) {
            super(mob);
        }

        void sideways(float ahead, float aside, double speed) {
            strafe(ahead, aside);
            speedModifier = speed;
        }
    }
}
