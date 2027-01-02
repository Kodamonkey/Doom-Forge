package dev.doomforge.rival;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Toll;
import dev.doomforge.combat.core.WeaponKind;
import dev.doomforge.config.RivalConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Alertness;
import dev.doomforge.foe.HasSenses;
import dev.doomforge.foe.MakesBlows;
import dev.doomforge.foe.ReactsToBlows;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.Turns;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.mobility.QuickFeet;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.core.Deed;
import dev.doomforge.progress.Progress;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.rival.core.Answer;
import dev.doomforge.rival.core.Hit;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Mood;
import dev.doomforge.rival.core.Moods;
import dev.doomforge.rival.core.Plan;
import dev.doomforge.rival.core.PoseTrack;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Senses;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.rival.core.Tether;
import dev.doomforge.sorcery.ArcaneBolt;
import dev.doomforge.sorcery.ConvergenceSphere;
import dev.doomforge.sorcery.FarnessField;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody who fights like a player (fights design, section 10). Its {@link Mind} decides, {@link Strikes} makes its
 * blows and this is the body: it walks, answers, waits for whoever it has killed and tells the clients what they need
 * to draw it.
 */
public abstract class Rival extends Monster implements MakesBlows, ReactsToBlows, HasSenses {
    private static final EntityDataAccessor<Byte> STANCE = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> POSTURE = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.FLOAT);
    /** The weapon is out, or the hands are up: it fights. */
    private static final EntityDataAccessor<Boolean> DRAWN = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.BOOLEAN);
    /** Its bar, for the client to know whose is each one on the screen. */
    private static final EntityDataAccessor<Optional<UUID>> BAR = SynchedEntityData.defineId(Rival.class, EntityDataSerializers.OPTIONAL_UUID);

    /** Blocks per tick from which it leans as whoever runs, times {@link #walkingPace()}. */
    private static final double RUNS = 0.215;
    private static final int DRAWS_AFTER = 12;
    private static final int SHEATHES_AFTER = 60;
    /** Ticks without a fight after which one that has its place is whole again. */
    private static final int MENDS_AFTER = 100;
    /** How far a wandering one follows whoever it fights, and from how far it sees them. */
    private static final double ZONE = 40;
    /** Ticks that whoever has beaten a guardian is still left alone. */
    private static final int LEAVES = 100;
    private static final double SIGHT = 24;
    private static final double BAR_SEEN_FROM = ZONE + 8;
    /** One that waits sees them only from here. */
    private static final double WAITING_SIGHT = 12;
    /** Ticks it looks for whoever has left its sight. */
    private static final int REMEMBERS = 300;
    private static final int PATH_EVERY = 15;
    private static final int HIDE_EVERY = 25;
    /** Ticks it is given to walk home, and at least for each block of the way: half as many again as the slowest needs. */
    private static final int WALKS_HOME = 300;
    private static final double WALKS_BLOCK = 7.5;
    /** Nearer than this a blow is no farewell. */
    private static final double STRIKES_FROM = 6;
    /** One that has a hall goes back to the middle of it. */
    private static final double MIDDLE = 1.5;
    private static final double FAR_OFF = 18;
    private static final float HEALS_HIDDEN = 0.1f;
    private static final float HEALS_LEAVING = 1;
    private static final Vec3 NOWHERE = new Vec3(0, -10_000, 0);

    /** What the client remembers of how it was moving. Nothing uses it on a server. */
    public final PoseTrack body = new PoseTrack();
    private final RivalFeet feet;
    private final RivalEyes eyes = new RivalEyes(this);
    private final Moods moods = new Moods();
    private final ServerBossEvent bar;
    @Nullable
    private Mind mind;
    /** Whoever it fights. Minecraft forgets a target after three seconds behind a pillar; a rival does not. */
    @Nullable
    private LivingEntity quarry;
    private long seenAt;
    /** Whoever has just beaten a guardian, and until when they are left alone. */
    @Nullable
    private UUID leftTo;
    private long leftUntil;
    /** Where it goes back to; null until it has one. */
    @Nullable
    private Vec3 home;
    /** What its opponent has drawn it away since the fight began. */
    private final Tether tether = new Tether();
    /** Who draws it. With another one it begins again. */
    @Nullable
    private LivingEntity drawer;
    private int homeWithin = WALKS_HOME;
    /** What it looks at while it waits for its revenge; null if it does not. */
    @Nullable
    private Vec3 watches;
    private Vec3 ground = NOWHERE;
    /** Kept, so as not to read the config every tick. */
    @Nullable
    private RivalBody numbers;
    private boolean ready;
    /** It was saved with nobody left to fight. */
    private boolean restful;
    private boolean reaches = true;
    private boolean clear = true;
    private boolean cornered;
    /** The next damage of this player's was dodged. */
    private boolean dodged;
    /** What comes next was already asked about in {@link #onBlow}. */
    @Nullable
    private ServerPlayer asked;
    private float through;
    private int stanceSince;
    private final int[] bolts = {-1, -1, -1, -1};
    private int lastBolt;

    protected Rival(EntityType<? extends Rival> type, Level level) {
        super(type, level);
        xpReward = 20;
        feet = new RivalFeet(this);
        moveControl = feet;
        bar = new ServerBossEvent(getDisplayName(), barColor(), barOverlay());
        bar.setVisible(false);
        entityData.set(BAR, Optional.of(bar.getId()));
    }

    public static AttributeSupplier.Builder attributes(RivalBody body) {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, body.health())
                .add(Attributes.ARMOR, body.armor())
                .add(Attributes.MOVEMENT_SPEED, RivalFeet.attribute(body.speed()))
                .add(Attributes.FOLLOW_RANGE, ZONE)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.STEP_HEIGHT, 1);
    }

    // What makes each one different.

    /** Its health, armour and speed, read whenever it enters a world. */
    protected abstract RivalBody body();

    /** A new mind, the first time it needs one. */
    protected abstract Mind createMind(long now);

    /** The achievement of whoever defeats it, and the name of the victory. */
    public abstract EmberSource prize();

    /** Of its health on the screen, drawn by {@code RivalBar}. A constant: it is asked for before there is anything else. */
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.GREEN;
    }

    /** With notches, for whoever changes on the way. A constant too. */
    protected BossEvent.BossBarOverlay barOverlay() {
        return BossEvent.BossBarOverlay.PROGRESS;
    }

    /** Another phase: another colour and what it is about, until told otherwise. */
    protected final void dressBar(BossEvent.BossBarColor color, Component name) {
        bar.setColor(color);
        bar.setName(name);
    }

    protected Moods.Tuning moods() {
        return RivalConfig.moods();
    }

    /** Ticks of looking at whoever it meets before its weapon is out. */
    protected int drawsAfter() {
        return DRAWS_AFTER;
    }

    /** Ticks it goes on waiting for whoever it has lost sight of. */
    protected int remembers() {
        return REMEMBERS;
    }

    /** Blocks beyond which it has lost whoever it fights. */
    protected double follows() {
        return ZONE + 4;
    }

    /** Whether it waits for whoever it kills. A guardian does not: it has its place already. */
    protected boolean seeksRevenge() {
        return true;
    }

    /** It could hurt them where they are. */
    protected boolean canReach(LivingEntity target) {
        if (distance(this, target) < 3 && Math.abs(target.getY() - getY()) < 1.8) {
            return true;
        }
        Path path = getNavigation().createPath(target, 1);
        return path != null && path.canReach();
    }

    /** The stance has just changed: the moment for its sounds and its lights. */
    protected void onStance(Stance stance) {
    }

    /** Every tick in which it fights, before it thinks: a phase could begin here. */
    protected void onDuel(LivingEntity target, long now) {
    }

    // What everybody sees.

    public final Stance stance() {
        Stance[] all = Stance.values();
        return all[Math.clamp(entityData.get(STANCE), 0, all.length - 1)];
    }

    /** Ticks in its stance, as far as this side knows. */
    public final int stanceAge() {
        return tickCount - stanceSince;
    }

    /** From 0 to 1; 1 for whoever has no posture. */
    public final float posture() {
        return entityData.get(POSTURE);
    }

    public final boolean drawn() {
        return entityData.get(DRAWN);
    }

    /** Whether this bar of the interface is the one of its health. */
    public final boolean owns(UUID barId) {
        return entityData.get(BAR).filter(barId::equals).isPresent();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STANCE.equals(key)) {
            stanceSince = tickCount;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
            double x = getX() - xo;
            double z = getZ() - zo;
            double forward = x * ahead.x + z * ahead.z;
            body.motion.tick(forward, x * ahead.z - z * ahead.x, getY() - yo, onGround(),
                    forward > 0 && Math.hypot(x, z) > RUNS * walkingPace()); // Nobody runs backwards, not even in a leap.
        }
    }

    @Override
    public double stepsUpTo() {
        return 1.3;
    }

    /** In a fight its body looks where it is going to strike, not where Minecraft would let it lag behind the head. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                if (drawn()) {
                    yBodyRot = Mth.approachDegrees(yBodyRot, getYRot(), 40);
                } else {
                    super.clientTick();
                }
            }
        };
    }

    // Who it is.

    protected final Mind mind() {
        if (mind == null) {
            mind = createMind(level().getGameTime());
        }
        return mind;
    }

    public final Mood mood() {
        return moods.mood();
    }

    /** Somebody is still in the fight with it. */
    protected final boolean fighting() {
        return moods.mood() != Mood.IDLE && moods.mood() != Mood.RETURNING;
    }

    public final boolean waiting() {
        return watches != null;
    }

    @Nullable
    public final Vec3 home() {
        return home;
    }

    /** From now on this is its place: it goes back there, and nobody takes it further than its leash. */
    protected final void settleAt(Vec3 place) {
        home = place;
    }

    /** From centre to centre, on the ground. */
    static double distance(Entity a, Entity b) {
        return Math.hypot(b.getX() - a.getX(), b.getZ() - a.getZ());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STANCE, (byte) 0);
        builder.define(POSTURE, 1f);
        builder.define(DRAWN, false);
        builder.define(BAR, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Busy());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.75) {
            @Override
            public boolean canUse() {
                return !keepsStill() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return !keepsStill() && super.canUse();
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this, Monster.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::notices));
    }

    private RivalBody legs() {
        return numbers != null ? numbers : body();
    }

    @Override
    public double pace() {
        return QuickFeet.pace();
    }

    /** How many times as fast as its numbers say it walks. */
    protected double walkingPace() {
        return pace();
    }

    @Override
    public boolean turnsAsItSays() {
        return true;
    }

    /** Degrees that its body turns in a tick while it walks. */
    protected float turnsBy() {
        return 180;
    }

    /** With nobody around it stands where it is. */
    protected boolean keepsStill() {
        return waiting();
    }

    @Override
    public final boolean keepsItsFight() {
        return true;
    }

    @Override
    public final boolean staysPut() {
        return keepsStill();
    }

    @Override
    public final boolean attends() {
        return moods.mood() != Mood.RETURNING;
    }

    private boolean notices(LivingEntity who) {
        double sight = waiting() ? WAITING_SIGHT : SIGHT;
        return distanceToSqr(who) < sight * sight && (home == null || leash() > who.position().distanceTo(home));
    }

    private double leash() {
        return keepsHome() ? moods().leash() : Math.max(ZONE, moods().leash());
    }

    /** Its body has better things to do than stroll or look around. */
    private final class Busy extends Goal {
        private Busy() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return moods.mood() != Mood.IDLE;
        }
    }

    // The fight.

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level().isClientSide) {
            return;
        }
        RivalBody body = body();
        numbers = body;
        base(Attributes.MAX_HEALTH, body.health());
        base(Attributes.ARMOR, body.armor());
        base(Attributes.MOVEMENT_SPEED, RivalFeet.attribute(body.speed()));
        if (!ready) {
            ready = true;
            setHealth(getMaxHealth());
            arm();
        }
        setHealth(restful && keepsHome() ? getMaxHealth() : Math.min(getHealth(), getMaxHealth()));
        restful = false;
        bar.setName(getDisplayName());
    }

    private void base(Holder<Attribute> which, double value) {
        AttributeInstance attribute = getAttribute(which);
        if (attribute != null) {
            attribute.setBaseValue(value);
        }
    }

    /** What it carries, the first time it enters a world. */
    protected void arm() {
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        long now = level().getGameTime();
        LivingEntity target = opponent(now);
        if (onGround() && !isInFluidType() && !feet.dodging()) {
            ground = position();
        }
        if (target != null && home == null) {
            home = ground.y > NOWHERE.y ? ground : position();
        }
        Mood before = moods.mood();
        Mood mood = moods.update(now, facts(target), new Moods.Tuning(moods().stare(), moods().unreachable(), leash(),
                this instanceof Guardian ? MIDDLE : moods().home()));
        if (mood != before) {
            onMood(before, mood, target);
        }
        switch (mood) {
            case IDLE -> idle(now);
            case STARING -> stare(target, now);
            case FIGHTING, BESIEGING -> fight(target, now);
            case HIDING -> hide(target, now);
            case RETURNING -> goHome(now);
        }
        show(now);
    }

    @Nullable
    private LivingEntity opponent(long now) {
        if (moods.mood() == Mood.RETURNING) {
            quarry = null;
            setTarget(null);
            return null;
        }
        if (getTarget() != null) {
            quarry = getTarget();
        }
        if (quarry == null) {
            return null;
        }
        if (getSensing().hasLineOfSight(quarry)) {
            seenAt = now;
        }
        boolean there = quarry.isAlive() && !quarry.isRemoved() && quarry.level() == level() && canAttack(quarry)
                && distance(this, quarry) <= follows() && now - seenAt < remembers();
        quarry = there ? quarry : null;
        if (getTarget() != quarry) {
            setTarget(quarry);
        }
        return quarry;
    }

    /** Whoever fights a guardian is his alone, unless they strike this one. */
    @Override
    public boolean canAttack(LivingEntity who) {
        return super.canAttack(who) && (this instanceof Guardian || who == getLastHurtByMob() || !(who instanceof Player) || !duels(who));
    }

    /** Also while he falls, and a little longer: then they are told what they have won. Not if he only lets them go. */
    private boolean duels(LivingEntity who) {
        long now = level().getGameTime();
        List<Rival> guardians = level().getEntitiesOfClass(Rival.class, who.getBoundingBox().inflate(ZONE),
                rival -> rival instanceof Guardian && rival.fighting() && rival.getTarget() == who);
        if (guardians.stream().anyMatch(Rival::isDeadOrDying)) {
            leftTo = who.getUUID();
            leftUntil = now + LEAVES;
        }
        return !guardians.isEmpty() || now < leftUntil && who.getUUID().equals(leftTo);
    }

    /** As if it had just seen whoever it fights: what it remembers begins to count again. */
    protected final void seesAgain() {
        seenAt = level().getGameTime();
    }

    private Moods.Facts facts(@Nullable LivingEntity target) {
        if (target != null && tickCount % PATH_EVERY == 0 && !Strikes.of(this).busy() && !Stagger.active(this)) {
            reaches = canReach(target);
        }
        boolean shielded = target instanceof Player player && FarnessField.isUp(player);
        double strayed = target == null ? 0 : strayed(target);
        double fromHome = home == null ? 0 : Math.hypot(getX() - home.x, getZ() - home.z);
        return new Moods.Facts(target != null, reaches, shielded, fromHome, strayed, home != null);
    }

    /** Whoever runs from it is let go. But if it is the one that backs off, a wandering one takes its place with it. */
    private double strayed(LivingEntity target) {
        if (home != null && this instanceof Guardian) {
            return Math.hypot(getX() - home.x, getZ() - home.z); // It has a hall to keep, whoever leaves.
        }
        if (target != drawer) {
            drawer = target;
            tether.untie();
        }
        double strayed = tether.strays(getX(), getZ(), target.getX(), target.getZ());
        if (home != null && !keepsHome() && (home.x != tether.x() || home.z != tether.z())) {
            home = new Vec3(tether.x(), ground.y > NOWHERE.y ? ground.y : getY(), tether.z());
        }
        return strayed;
    }

    private void onMood(Mood before, Mood mood, @Nullable LivingEntity target) {
        if (mood == Mood.RETURNING || mood == Mood.IDLE) {
            tether.untie();
            drawer = null;
            homeWithin = home == null ? WALKS_HOME
                    : (int) Math.max(WALKS_HOME, WALKS_BLOCK * Math.hypot(getX() - home.x, getZ() - home.z));
        }
        if (mood == Mood.STARING) {
            reaches = true;
            feet.stand();
            if (target instanceof ServerPlayer player) {
                greets(player);
            }
        } else if (mood == Mood.RETURNING) {
            Strikes.of(this).cut();
        } else if (mood == Mood.IDLE) {
            recover();
            if (!waiting() && !keepsHome()) {
                home = null;
            }
        }
    }

    /** It has seen this player, who is told of it. */
    protected void greets(ServerPlayer player) {
        RivalSounds.greet(this, player);
    }

    /** Its place is its own even with nobody around, and its leash is short. */
    protected boolean keepsHome() {
        return waiting();
    }

    /** As new, with nobody left to fight. */
    protected void recover() {
        setHealth(getMaxHealth());
        feet.stand();
        mind().rest(level().getGameTime());
    }

    private void idle(long now) {
        if (drawn() && moods.age(now) > SHEATHES_AFTER) {
            entityData.set(DRAWN, false);
        }
        // Struck just now, it is about to find out by whom.
        boolean struck = getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() <= MENDS_AFTER;
        if (keepsHome() && getHealth() < getMaxHealth() && moods.age(now) > MENDS_AFTER && !struck) {
            recover(); // The fight in which it was wounded ended with the world.
        }
        if (watches != null && Alertness.calm(this)) {
            getLookControl().setLookAt(watches.x, watches.y + 0.5, watches.z, 10, 30);
            setYRot(Mth.approachDegrees(getYRot(), feet.yawTo(watches), 8));
        }
    }

    private void stare(LivingEntity target, long now) {
        feet.stand();
        feet.face(target);
        if (moods.age(now) >= drawsAfter()) {
            draw();
        }
    }

    private void draw() {
        if (!drawn()) {
            entityData.set(DRAWN, true);
            onDraw();
        }
    }

    protected void onDraw() {
    }

    private void fight(LivingEntity target, long now) {
        draw();
        Mind mind = mind();
        onDuel(target, now);
        if (target instanceof ServerPlayer player) {
            Turns.claim(this, player);
            Revenge.fights(this, player, now);
        }
        if (tickCount % 4 == 0) {
            cornered = feet.cornered();
        }
        Senses senses = eyes.look(target, cornered, clear);
        clear = true;
        Strikes strikes = Strikes.of(this);
        boolean staggered = Stagger.active(this);
        if (staggered || strikes.busy()) {
            feet.stopDodging();
            setXxa(0);
            mind.endure(now, senses, staggered);
            return;
        }
        Plan plan = mind.think(now, senses);
        if (plan.dodge() != Plan.Dodge.NONE) {
            feet.dodge(plan.dodge(), target);
        }
        if (feet.dodging()) {
            feet.keepDodging(target);
            return;
        }
        if (plan.attack() != null && strikes.ready()) {
            clear = !(target instanceof ServerPlayer player) || Turns.clear(this, player, plan.attack());
            if (clear) {
                feet.stand();
                feet.face(target);
                mind.began(plan.attack(), now);
                strikes.start(plan.attack(), target);
                return;
            }
        }
        if (senses.shielded()) {
            double edge = FarnessField.radius() + 1;
            plan = Plan.walk(Plan.Feet.CIRCLE, Math.max(plan.near(), edge), Math.max(plan.far(), edge + 2));
        }
        feet.follow(plan, target, legs(), mind.stance().covers());
    }

    /** Out of their sight, or far off where there is nothing to hide behind; covered, and healing once it is there. */
    private void hide(LivingEntity target, long now) {
        Senses senses = eyes.look(target, false, true);
        mind().shelter(now, senses);
        if (target instanceof ServerPlayer player) {
            Revenge.fights(this, player, now);
        }
        if (!senses.sees() || distance(this, target) > FAR_OFF) {
            feet.stand();
            heal(HEALS_HIDDEN);
            return;
        }
        if (moods.age(now) % HIDE_EVERY == 0 || getNavigation().isDone()) {
            Vec3 place = cover(target);
            if (place != null) {
                feet.go(place, legs().rush());
                return;
            }
        }
        if (getNavigation().isDone()) {
            feet.follow(Plan.walk(Plan.Feet.BACK_OFF, 0, 0), target, legs(), false);
        }
    }

    /** Somewhere they do not see, or at least further away. */
    @Nullable
    private Vec3 cover(LivingEntity from) {
        Vec3 away = null;
        Vec3 post = tether.tied() ? new Vec3(tether.x(), getY(), tether.z()) : home;
        for (int i = 0; i < 10; i++) {
            Vec3 place = i % 2 == 0 ? DefaultRandomPos.getPosAway(this, 14, 6, from.position())
                    : DefaultRandomPos.getPos(this, 14, 6);
            if (place == null || post != null && place.distanceTo(post) > leash() - 2) {
                continue;
            }
            HitResult between = level().clip(new ClipContext(from.getEyePosition(), place.add(0, 1.5, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (between.getType() != HitResult.Type.MISS) {
                return place;
            }
            away = away == null || place.distanceTo(from.position()) > away.distanceTo(from.position()) ? place : away;
        }
        return away;
    }

    private void goHome(long now) {
        if (home == null) {
            return;
        }
        feet.go(home, legs().rush());
        heal(HEALS_LEAVING); // Following it home hitting its back is not a way to win.
        // Whatever stands in the way, it does not stay out for ever.
        if (moods.age(now) > homeWithin) {
            if (keepsHome()) {
                moveTo(home.x, home.y, home.z);
            } else {
                home = position(); // Any place is as good as another for a wandering one.
            }
            getNavigation().stop();
        }
    }

    private void show(long now) {
        Mind mind = mind();
        Stance stance = moods.mood() == Mood.STARING && !drawn() ? Stance.STARING : mind.stance();
        if (stance != stance()) {
            entityData.set(STANCE, (byte) stance.ordinal());
            onStance(stance);
        }
        entityData.set(POSTURE, mind.posture());
        bar.setProgress(Math.clamp(getHealth() / getMaxHealth(), 0, 1));
        boolean fighting = fighting();
        if (fighting && getTarget() instanceof ServerPlayer player && !bar.getPlayers().contains(player)
                && distance(this, player) <= ZONE + 8) {
            bar.addPlayer(player);
        }
        if (bar.isVisible() != fighting) {
            bar.setVisible(fighting);
            if (!fighting) {
                bar.removeAllPlayers();
            }
        }
        if (tickCount % 20 == 0) {
            for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
                if (player.isRemoved() || player.level() != level() || distance(this, player) > BAR_SEEN_FROM) {
                    bar.removePlayer(player);
                }
            }
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        if (bar != null) {
            bar.setName(getDisplayName());
        }
    }

    // Its blows.

    @Override
    public void onBlowsOver(boolean cut) {
        mind().ended(cut, level().getGameTime());
    }

    /** One of its own spells is in the air. */
    protected final void remember(@Nullable ArcaneBolt bolt) {
        if (bolt != null) {
            bolts[lastBolt++ % bolts.length] = bolt.getId();
        }
    }

    /** Also one that comes back: whoever returns it has earned it. */
    final boolean isOwnBolt(Projectile projectile) {
        for (int id : bolts) {
            if (id == projectile.getId()) {
                return true;
            }
        }
        return false;
    }

    // What reaches it.

    @Override
    public BlowResult onBlow(ServerPlayer attacker, BlowKind kind, WeaponKind weapon, int hit) {
        Vec3 from = attacker.position();
        Answer answer = decide(new Hit(kind, weapon, hit, eyes.inFront(from), age(attacker, kind), toll(attacker, kind)), attacker);
        if (kind == BlowKind.CRITICAL) {
            eyes.struckByCritical(attacker);
        }
        if (attacker == drawer && !kind.thrown() && distance(this, attacker) < STRIKES_FROM) {
            tether.untie(); // Whoever comes back to strike it is not running.
        }
        asked = answer.result() == BlowResult.LANDS ? attacker : null;
        dodged = answer.dodges();
        through = answer.through();
        return answer.result();
    }

    /** Ticks since the player began this blow. */
    private int age(ServerPlayer attacker, BlowKind kind) {
        if (!kind.ofCombo() && kind != BlowKind.CRITICAL) {
            return 0;
        }
        CombatData.Worth worth = CombatAttachments.data(attacker).worth;
        if (worth != null) {
            return (int) Math.clamp(level().getGameTime() - worth.since(), 0, 100);
        }
        return (int) Math.clamp(level().getGameTime() - CombatAttachments.data(attacker).combo.hitStart(), 0, 100);
    }

    /** What the strike that makes this blow takes from a posture; without the new core, only a form says so itself. */
    @Nullable
    public static Toll toll(ServerPlayer attacker, BlowKind kind) {
        CombatData.Worth worth = CombatAttachments.data(attacker).worth;
        if (worth != null) {
            return worth.toll();
        }
        ComboState combo = CombatAttachments.data(attacker).combo;
        return ServerConfig.newCore() && kind == BlowKind.of(combo.move()) && combo.spec() != null ? Toll.of(combo) : null;
    }

    private Answer decide(Hit hit, @Nullable Entity by) {
        long now = level().getGameTime();
        if (!isAlive() || moods.mood() == Mood.IDLE || moods.mood() == Mood.RETURNING) {
            return Answer.LANDS;
        }
        moods.provoked(now);
        // Whoever strikes it is fighting it, even if it is busy with somebody else.
        if (by instanceof ServerPlayer player && distance(this, player) <= BAR_SEEN_FROM) {
            bar.addPlayer(player);
        }
        boolean stood = mind().posture() > 0;
        Answer answer = mind().answer(hit, now);
        if (answer.stagger() > 0) {
            feet.stopDodging();
            Stagger.apply(this, answer.stagger());
        } else if (answer.cuts()) {
            Strikes.of(this).cut();
        }
        if (stood && mind().stance() == Stance.BROKEN) {
            RivalSounds.broken(this);
            Stagger.open(this);
        }
        if (answer.result() != BlowResult.LANDS) {
            onStopped(hit.kind(), answer, by);
        }
        return answer;
    }

    /** Its guard, its parry or its shield has stopped something. */
    protected void onStopped(BlowKind kind, Answer answer, @Nullable Entity by) {
    }

    @Override
    public float letsThrough() {
        return through;
    }

    @Override
    public void onParried(ServerPlayer by) {
        boolean stood = mind().posture() > 0;
        giveIn(mind().parried(level().getGameTime(), CombatAttachments.data(by).guard.lastParry()), stood);
    }

    @Override
    public void onStepped(ServerPlayer by, float posture) {
        boolean stood = mind().posture() > 0;
        giveIn(mind().stepped(level().getGameTime(), posture), stood);
    }

    /** It has lost posture to a defence: helpless for {@code ticks} if that was all it had. */
    private void giveIn(int ticks, boolean stood) {
        if (ticks > 0) {
            Stagger.apply(this, ticks);
        }
        if (stood && mind().stance() == Stance.BROKEN) {
            RivalSounds.broken(this);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return waiting() && !(source.getEntity() instanceof Player) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || !isAlive() || isInvulnerableTo(source)) {
            return super.hurt(source, amount);
        }
        Entity by = source.getEntity();
        boolean known = asked != null && by == asked || through > 0;
        boolean goesBy = dodged;
        asked = null;
        dodged = false;
        through = 0;
        if (goesBy) {
            RivalSounds.dodge(this);
            return false;
        }
        if (!known && by != null && by != this && !wasAsked(source)) {
            // An arrow, the claws of a golem or a blow of Minecraft's own: it covers itself from them the same way.
            Entity thing = source.getDirectEntity();
            boolean thrown = thing instanceof Projectile;
            Vec3 from = thing != null ? thing.position() : by.position();
            Answer answer = decide(new Hit(thrown ? BlowKind.BOLT : BlowKind.COMBO, WeaponKind.NORMAL, 0, eyes.inFront(from), 0), by);
            if (answer.dodges()) {
                return false;
            }
            if (answer.result() != BlowResult.LANDS) {
                if (level() instanceof ServerLevel server) {
                    CombatSounds.GUARD.play(server, position().add(0, 1.3, 0));
                }
                return false;
            }
        }
        return super.hurt(source, amount);
    }

    /** What the rest of the mod asks about before hurting. */
    private static boolean wasAsked(DamageSource source) {
        return source.getEntity() instanceof ServerPlayer && (source.getDirectEntity() instanceof ArcaneBolt
                || source.getDirectEntity() instanceof ConvergenceSphere);
    }

    // Winning and losing.

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level) || !isDeadOrDying()) {
            return;
        }
        bar.removeAllPlayers();
        ServerPlayer winner = source.getEntity() instanceof ServerPlayer player ? player
                : getKillCredit() instanceof ServerPlayer player ? player : null;
        WaitingRivals waiting = WaitingRivals.of(level.getServer());
        if (winner != null && waiting.awaits(getUUID(), winner)) {
            Deeds.done(winner, Deed.REVENGE);
        }
        waiting.forget(level.getServer(), getUUID());
        if (winner != null) {
            reward(winner);
        }
        onDefeat(level, winner);
    }

    /** What whoever defeats it gets. A guardian does it in {@link #onDefeat}, for everybody who was there. */
    protected void reward(ServerPlayer winner) {
        RivalRecord.won(winner, prize());
        Progress.award(winner, prize());
    }

    protected void onDefeat(ServerLevel level, @Nullable ServerPlayer winner) {
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel level) {
            WaitingRivals.of(level.getServer()).forget(level.getServer(), getUUID());
        }
        bar.removeAllPlayers();
        super.remove(reason);
    }

    /** It has killed this player: back to firm ground, whole, and there it stays until somebody defeats it. */
    final void await(ServerPlayer dead) {
        Strikes.of(this).cut();
        feet.stopDodging();
        // It keeps its post, unless backing off has taken the fight away from it: it waits by their tombstone.
        boolean near = waiting() && home != null
                && (moods.mood() == Mood.RETURNING || Math.hypot(dead.getX() - home.x, dead.getZ() - home.z) <= leash());
        Vec3 place = near ? home : ground.y > NOWHERE.y ? ground : position();
        home = place;
        watches = dead.position();
        stopRiding();
        clearFire();
        removeAllEffects();
        setDeltaMovement(Vec3.ZERO);
        teleportTo(place.x, place.y, place.z);
        setYRot(feet.yawTo(watches));
        setYHeadRot(getYRot());
        quarry = null;
        setTarget(null);
        setLastHurtByMob(null);
        moods.forget();
        tether.untie();
        recover();
        WaitingRivals.of(dead.server).add(dead, this, place);
    }

    @Override
    protected void onBelowWorld() {
        if (waiting() && home != null) {
            setDeltaMovement(Vec3.ZERO);
            teleportTo(home.x, home.y, home.z);
        } else {
            super.onBelowWorld();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (waiting() && isOnFire() && !level().isClientSide) {
            clearFire();
        }
    }

    // How it lives in the world.

    @Override
    public boolean requiresCustomPersistence() {
        return waiting() || super.requiresCustomPersistence();
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return !waiting();
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return !waiting() && super.canUsePortal(allowPassengers);
    }

    /** Neither a boat nor a cart takes it anywhere. */
    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public int getMaxFallDistance() {
        return 3;
    }

    @Override
    public boolean isPreventingPlayerRest(Player player) {
        return moods.mood() != Mood.IDLE;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        SoundEvent own = stepSound();
        if (own != null) {
            playSound(own, 0.25f, 1.3f + random.nextFloat() * 0.2f);
        }
        super.playStepSound(pos, state);
    }

    @Nullable
    protected SoundEvent stepSound() {
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Ready", ready);
        tag.putBoolean("Restful", !fighting());
        put(tag, "Home", home);
        put(tag, "Watches", watches);
    }

    /** Whatever is missing or makes no sense is as if it had never been there. */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ready = tag.getBoolean("Ready");
        restful = tag.getBoolean("Restful");
        home = get(tag, "Home");
        watches = home == null ? null : get(tag, "Watches");
    }

    private static void put(CompoundTag tag, String key, @Nullable Vec3 at) {
        if (at != null) {
            CompoundTag place = new CompoundTag();
            place.putDouble("x", at.x);
            place.putDouble("y", at.y);
            place.putDouble("z", at.z);
            tag.put(key, place);
        }
    }

    @Nullable
    private static Vec3 get(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag place = tag.getCompound(key);
        Vec3 at = new Vec3(place.getDouble("x"), place.getDouble("y"), place.getDouble("z"));
        return Double.isFinite(at.x) && Double.isFinite(at.y) && Double.isFinite(at.z)
                && Level.isInSpawnableBounds(BlockPos.containing(at)) ? at : null;
    }
}
