package dev.doomforge.folk;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.folk.core.Cell;
import dev.doomforge.folk.core.FolkMind;
import dev.doomforge.folk.core.Footing;
import dev.doomforge.folk.core.Gesture;
import dev.doomforge.folk.core.Who;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.rival.core.PoseTrack;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Somebody who has come back: the body of one of {@link Who}. Its {@link FolkMind} decides, and it lives only while somebody is
 * near. {@link Folk} gives it to them and takes it away; losing it loses nobody.
 */
public final class Neighbour extends FolkBody {
    /** The gesture, and over it how many have begun: the same one again is news. */
    private static final EntityDataAccessor<Integer> DOES = SynchedEntityData.defineId(Neighbour.class, EntityDataSerializers.INT);
    private static final int GESTURE_BITS = 8;
    private static final byte WAVES = 100;
    /** When the hammer meets the iron, in its gesture. The poses count on it. */
    public static final int CONTACT = 30;
    public static final int WAVE_TICKS = 34;

    private static final double FOE_AT = 16;
    private static final int LOOKS_FOR_FOES_EVERY = 10;
    private static final double GUARD_AT = 4.5;
    /** Cosine of how far from the crosshair they may be. */
    private static final double FACED = 0.86;
    private static final int LOOKS_AT_HOME_EVERY = 100;
    private static final int GLANCE = 40;
    private static final int LOOKS_DOWN_EVERY = 5;
    /** Near enough to their place to be in it. */
    private static final double HERE = 0.8;
    /** More than a step above or below their place. */
    private static final double OTHER_FLOOR = 1.5;
    private static final float TURNS = 14;
    /** They turn their head to whoever talks; further round, their body too. */
    private static final float NECK = 50;
    private static final int REMARK_EVERY = 20;
    private static final int STAGE_REACH = 16;

    private final Who who;
    private final FolkMind mind;
    private final FolkFeet feet;

    // On the server.
    @Nullable
    private BlockPos post;
    private float facing;
    /** Where they work: their post, or next to it. */
    @Nullable
    private Vec3 place;
    @Nullable
    private Float stageFacing;
    @Nullable
    private LivingEntity foe;
    /** Whoever spoke to them last. */
    @Nullable
    private Player talker;
    /** Whoever last raised their guard at them. */
    @Nullable
    private Player guard;
    private int glance;
    private boolean inPassage;

    // On a client.
    public final PoseTrack body = new PoseTrack(9);
    private int doesSince;
    private int waveSince = -WAVE_TICKS;

    Neighbour(EntityType<? extends FolkBody> type, Level level, Who who) {
        super(type, level);
        this.who = who;
        mind = new FolkMind(who);
        feet = new FolkFeet(this);
        moveControl = feet;
    }

    public Who who() {
        return who;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DOES, 0);
    }

    // ---- What Folk asks of them

    /** From now on they work here. */
    void livesAt(BlockPos post, float facing) {
        this.post = post;
        this.facing = facing;
        place = null;
    }

    void livesNowhere() {
        post = null;
        place = null;
    }

    /**
     * @param at     null, wherever they are
     * @param facing null, towards whoever is nearest
     */
    void stage(@Nullable Vec3 at, @Nullable Float facing, Gesture gesture, int ticks) {
        stageFacing = facing;
        mind.stage(gesture, ticks);
        feet.stop();
        if (at == null || at.closerThan(position(), 0.3)) {
            return;
        }
        FolkGround ground = new FolkGround(level(), position(), this);
        Cell here = FolkGround.under(this);
        Cell there = FolkGround.cell(BlockPos.containing(at.x, at.y + 0.01, at.z));
        List<Cell> way = here.equals(there) ? List.of(there) : Footing.to(ground, here, there, STAGE_REACH);
        if (way.isEmpty()) {
            moveTo(at.x, at.y, at.z, facing == null ? getYRot() : facing, 0);
            yBodyRot = yHeadRot = getYRot();
        } else {
            List<Vec3> points = points(ground, way);
            points.set(points.size() - 1, at);
            feet.go(points, false);
        }
    }

    void unstage() {
        mind.unstage();
        feet.stop();
    }

    boolean isStaged() {
        return mind.isStaged();
    }

    /** This player has spoken to them. */
    void talks(Player player) {
        talker = player;
        mind.talks();
    }

    /** They look for a moment at whoever is near. */
    void glances() {
        glance = GLANCE;
    }

    /** Where they are, or where they are going. */
    Vec3 goal() {
        return feet.goal();
    }

    // ---- On the server

    @Override
    protected void customServerAiStep() {
        Player near = level().getNearestPlayer(this, Folk.THINKS);
        if (near == null) {
            feet.stop();
            return; // Nobody to see it.
        }
        if (post != null && (place == null || tickCount % LOOKS_AT_HOME_EVERY == 0)) {
            FolkGround ground = new FolkGround(level(), position(), this);
            place = Footing.near(ground, FolkGround.cell(post)).map(ground::floor).orElse(place == null ? Vec3.atBottomCenterOf(post) : place);
        }
        if (tickCount % LOOKS_FOR_FOES_EVERY == 0) {
            foe = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FOE_AT),
                    e -> e instanceof Enemy && e.isAlive() && e.distanceTo(this) <= FOE_AT && hasLineOfSight(e))
                    .stream().min((a, b) -> Double.compare(a.distanceToSqr(this), b.distanceToSqr(this))).orElse(null);
        }
        FolkMind.Orders orders = mind.tick(senses(near));
        // What they do on a stage begins once they are there.
        Gesture gesture = orders.state() == FolkMind.State.STAGED && feet.walking() ? Gesture.STAND : orders.gesture();
        entityData.set(DOES, orders.begun() << GESTURE_BITS | gesture.ordinal());
        walk(orders, near);
        if (orders.greets()) {
            level().broadcastEntityEvent(this, WAVES);
            glances();
        }
        if (orders.shouts()) {
            Folk.say(who, who.shout());
        } else if (orders.remarks() && tickCount % REMARK_EVERY == 0) {
            Folk.passing(this);
        }
        turn(orders, near);
    }

    private FolkMind.Senses senses(Player near) {
        FolkMind.Senses s = new FolkMind.Senses();
        s.time = level().getDayTime();
        s.player = near.distanceTo(this);
        Player guards = level().players().stream().filter(this::isGuardedAgainst).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        s.guard = guards != null;
        guard = guards != null ? guards : guard;
        s.foe = foe != null && foe.isAlive();
        s.walking = feet.walking();
        if (place != null) {
            s.fromHome = fromPlace();
            s.playerFromHome = near.position().distanceTo(place);
        }
        if (tickCount % LOOKS_DOWN_EVERY == 0) {
            // A place of their own can be one only if there is no other: then they stay.
            inPassage = (place == null || s.fromHome > HERE) && Footing.narrow(new FolkGround(level(), position(), this), FolkGround.under(this));
        }
        s.narrow = inPassage && !s.walking;
        return s;
    }

    /** As seen from above, unless they are on another floor. */
    private double fromPlace() {
        return Math.abs(getY() - place.y) > OTHER_FLOOR ? position().distanceTo(place) : Math.hypot(getX() - place.x, getZ() - place.z);
    }

    /** Still there to be looked at. */
    private Player orNear(@Nullable Player player, Player near) {
        return player != null && player.isAlive() && player.level() == level() ? player : near;
    }

    private boolean isGuardedAgainst(Player player) {
        if (player.isSpectator() || player.distanceTo(this) > GUARD_AT || !CombatAttachments.data(player).guard.stance()) {
            return false;
        }
        Vec3 way = position().subtract(player.position()).multiply(1, 0, 1).normalize();
        return Vec3.directionFromRotation(0, player.getYRot()).dot(way) > FACED && player.hasLineOfSight(this);
    }

    private void walk(FolkMind.Orders orders, Player near) {
        if (orders.walk() == FolkMind.Walk.NONE) {
            return;
        }
        FolkGround ground = new FolkGround(level(), position(), this);
        Cell here = FolkGround.under(this);
        switch (orders.walk()) {
            case NONE -> { }
            case BACK -> {
                // From somebody, turning to them; from their work, as they are.
                if (orders.gesture() == Gesture.WARY) {
                    setYRot(yawTo(orNear(guard, near).position()));
                }
                Vec3 back = Vec3.directionFromRotation(0, getYRot()).scale(-1);
                double far = Footing.back(ground, getX(), here.y(), getZ(), back.x, back.z, orders.far());
                if (far > 0) {
                    feet.go(List.of(position().add(back.scale(far))), true);
                }
            }
            case ASIDE -> {
                Vec3 look = near.getViewVector(1);
                Cell home = post == null ? here : FolkGround.cell(post);
                feet.go(points(ground, Footing.aside(ground, here, near.getX(), near.getZ(), look.x, look.z, home)), false);
            }
            case HOME -> {
                List<Cell> way = Footing.to(ground, here, FolkGround.cell(BlockPos.containing(place.x, place.y + 0.01, place.z)), STAGE_REACH);
                if (!way.isEmpty()) {
                    feet.go(points(ground, way), false);
                } else if (!Folk.isWatched(this)) {
                    moveTo(place.x, place.y, place.z, facing, 0);
                }
            }
            case AHEAD -> {
                Vec3 ahead = Vec3.directionFromRotation(0, facing);
                double far = Footing.back(ground, getX(), here.y(), getZ(), ahead.x, ahead.z, orders.far());
                if (far > 0) {
                    feet.go(List.of(position().add(ahead.scale(far))), false);
                }
            }
        }
    }

    private static List<Vec3> points(FolkGround ground, List<Cell> way) {
        List<Vec3> points = new ArrayList<>();
        way.forEach(cell -> points.add(ground.floor(cell)));
        return points;
    }

    private void turn(FolkMind.Orders orders, Player near) {
        glance = Math.max(0, glance - 1);
        if (feet.walking()) {
            if (orders.gesture() == Gesture.WARY) {
                getLookControl().setLookAt(orNear(guard, near));
            }
            return;
        }
        float wants = facing;
        if (post == null) {
            wants = getYRot();
        }
        Player whom = mind.isTalking() ? orNear(talker, near) : near;
        LivingEntity looks = glance > 0 ? whom : null;
        if (orders.state() == FolkMind.State.STAGED) {
            wants = stageFacing != null ? stageFacing : yawTo(near.position()) + (orders.gesture() == Gesture.TURN_BACK ? 180 : 0);
            looks = switch (orders.gesture()) {
                case TURN_BACK, LOOK_FAR, HAMMER, INSPECT, PACK -> null;
                default -> near;
            };
        } else if (orders.state() == FolkMind.State.ALERT && foe != null) {
            wants = yawTo(foe.position());
            looks = foe;
        } else if (orders.gesture() == Gesture.WARY) {
            looks = orNear(guard, near);
            wants = yawTo(looks.position());
        } else if (mind.isTalking() || place != null && fromPlace() > HERE && orders.gesture() == Gesture.STAND) {
            float to = yawTo(whom.position());
            wants = Math.abs(Mth.wrapDegrees(to - getYRot())) > NECK ? to : getYRot();
            looks = whom;
        }
        setYRot(Mth.approachDegrees(getYRot(), wants, TURNS));
        if (looks != null) {
            getLookControl().setLookAt(looks);
        }
    }

    private float yawTo(Vec3 at) {
        return (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90;
    }

    /** Minecraft turns the body after the head. These turn it when they mean to. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = getYRot();
                yHeadRot = Mth.rotateIfNecessary(yHeadRot, yBodyRot, getMaxHeadYRot());
            }
        };
    }

    // ---- On a client

    public Gesture gesture() {
        return Gesture.of(entityData.get(DOES) & (1 << GESTURE_BITS) - 1);
    }

    /** Different for each gesture that begins. */
    public int gestureNumber() {
        return entityData.get(DOES);
    }

    public float gestureAge(float partialTick) {
        return tickCount - doesSince + partialTick;
    }

    /** Ticks since the hand went up; more than {@link #WAVE_TICKS}, it is down. */
    public float waveAge(float partialTick) {
        return tickCount - waveSince + partialTick;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DOES.equals(key)) {
            doesSince = tickCount;
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WAVES) {
            waveSince = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            return;
        }
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        double x = getX() - xo;
        double z = getZ() - zo;
        body.motion.tick(x * ahead.x + z * ahead.z, x * ahead.z - z * ahead.x, getY() - yo, onGround(), false);
        int age = tickCount - doesSince;
        Gesture gesture = gesture();
        int at = gesture.ticks() == 0 ? age : age % gesture.ticks();
        switch (gesture) {
            case HAMMER -> {
                if (at == CONTACT) {
                    sound(SoundEvents.ANVIL_PLACE, 0.09F, 1.5F);
                    Vec3 iron = iron(ahead);
                    for (int i = 0; i < 5; i++) {
                        level().addParticle(ProgressRegistry.EMBER.get(), iron.x, iron.y, iron.z, (random.nextDouble() - 0.5) * 0.14,
                                0.05 + random.nextDouble() * 0.08, (random.nextDouble() - 0.5) * 0.14);
                    }
                }
            }
            case SMOKE -> {
                if (age == 1) {
                    sound(SoundEvents.FIRE_EXTINGUISH, 0.12F, 1.4F);
                }
                if (age < 45) {
                    Vec3 iron = iron(ahead).add((random.nextDouble() - 0.5) * 0.2, 0.05, (random.nextDouble() - 0.5) * 0.2);
                    level().addParticle(ParticleTypes.LARGE_SMOKE, iron.x, iron.y, iron.z, 0, 0.03, 0);
                }
            }
            case EAT -> {
                if (at == 30 || at == 46 || at == 62) {
                    sound(SoundEvents.GENERIC_EAT, 0.25F, 1);
                    ItemStack food = new ItemStack(who == Who.ZARZA ? Items.APPLE : Items.BREAD);
                    for (int i = 0; i < 4; i++) {
                        level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, food), getX() + ahead.x * 0.35, getEyeY() - 0.15,
                                getZ() + ahead.z * 0.35, (random.nextDouble() - 0.5) * 0.08, 0.05, (random.nextDouble() - 0.5) * 0.08);
                    }
                }
            }
            case PACK -> {
                if (at == 24 || at == 74) {
                    sound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.3F, 0.9F);
                }
            }
            default -> { }
        }
    }

    /** The piece in her tongs, as her poses hold it. */
    private Vec3 iron(Vec3 ahead) {
        return position().add(ahead.scale(0.95)).add(0, 1.1, 0);
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playLocalSound(getX(), getY() + 1, getZ(), sound, SoundSource.NEUTRAL, volume, pitch * (0.95F + random.nextFloat() * 0.1F), false);
    }
}
