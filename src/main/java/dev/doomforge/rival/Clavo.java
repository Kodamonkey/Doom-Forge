package dev.doomforge.rival;

import dev.doomforge.combat.core.Parry;
import dev.doomforge.config.ClavoConfig;
import dev.doomforge.config.GuardConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.FoeMove;
import dev.doomforge.foe.Open;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.BlowShape;
import dev.doomforge.mobility.core.Roll;
import dev.doomforge.place.core.BridgeSite;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.rival.core.ClavoMind;
import dev.doomforge.rival.core.ClavoRound;
import dev.doomforge.rival.core.ClavoTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Moods;
import dev.doomforge.rival.core.RivalBody;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.saga.Gifts;
import dev.doomforge.saga.core.Gift;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * Clavo, Never Beaten: a knight with his helmet on crooked who fights whoever steps on his bridge (saga design, enemies, 6). He
 * cannot kill anybody and nobody can kill him. {@link ClavoBridge} gives him a body and keeps what is saved of him.
 */
public class Clavo extends Rival {
    /** Ticks after which he fights whoever is on the bridge although nobody has let him say what he had to say. */
    private static final int TIRED_OF_WAITING = 240;
    /** Ticks off the bridge that he takes for leaving. */
    private static final int LEFT_AFTER = 60;
    /** And those after which he calls after them, while they can still hear it. */
    private static final int CALLS_AFTER = 10;
    /** Ticks that whoever goes under his sword may be early or late. */
    private static final int ABOUT = 2;
    private static final float LEAST = 1;
    private static final float GIVES_BACK = 10;
    /** Ticks after his sword goes down. */
    private static final int GIVES_AFTER = 20;

    @Nullable
    private BridgeSite bridge;
    /** Whoever this duel is with; the others help. */
    @Nullable
    private ServerPlayer duelist;
    private final List<ServerPlayer> lent = new ArrayList<>();
    private boolean ready;
    private int waited;
    private int offBridge;
    /** In this blow: they have gone low, and it has reached somebody. */
    private boolean low;
    private boolean landed;
    @Nullable
    private ServerPlayer spared;
    private int sparedAt;
    private ClavoRound told = ClavoRound.UNDER;
    private int failures;

    public Clavo(EntityType<? extends Clavo> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    static AttributeSupplier.Builder attributes() {
        return Rival.attributes(ClavoTuning.defaults().body()).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected RivalBody body() {
        return ClavoConfig.tuning().body();
    }

    @Override
    protected Mind createMind(long now) {
        return new ClavoMind(ClavoConfig.tuning(), random::nextFloat, told, now);
    }

    private ClavoMind clavo() {
        return (ClavoMind) mind();
    }

    public ClavoRound round() {
        return clavo().round();
    }

    /** On the ground, after his duel: he is somebody to talk to, and no longer an enemy. Both sides. */
    public static boolean isSeated(@Nullable Entity who) {
        return who instanceof Clavo clavo && clavo.stance() == Stance.SITTING;
    }

    /** What he says goes through whoever tells the story, and he does not begin before he has been let. */
    void ready(boolean now) {
        ready = now;
        waited = 0;
    }

    void guards(BridgeSite site) {
        bridge = site;
        settleAt(position());
    }

    // ---- His place

    @Override
    protected Moods.Tuning moods() {
        Moods.Tuning common = super.moods();
        return new Moods.Tuning(common.stare(), common.unreachable(), bridge == null ? common.leash() : 14, common.home());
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
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    /** Only whoever steps on his bridge without having had their duel, and until they leave it. */
    @Override
    public boolean canAttack(LivingEntity who) {
        if (!(who instanceof ServerPlayer player) || !super.canAttack(who)) {
            return false;
        }
        if (player == duelist && fighting() && clavo().round() == ClavoRound.SEATED) {
            return clavo().stance() != Stance.SITTING; // He finishes falling down first.
        }
        if (!ClavoBridge.owes(player)) {
            return false;
        }
        if (bridge == null) {
            return true;
        }
        return player == getTarget() ? offBridge < LEFT_AFTER
                : (ready || waited > TIRED_OF_WAITING) && isOn(player);
    }

    /** Where somebody has taken the planks away, as far down as he is himself. */
    private boolean isOn(Entity who) {
        return bridge != null && bridge.on(who.getX(), who.getY() + Math.max(0, bridge.floor() - getY()), who.getZ());
    }

    @Override
    protected void customServerAiStep() {
        LivingEntity target = getTarget();
        waited = target == null && level().players().stream().anyMatch(p -> p instanceof ServerPlayer player && ClavoBridge.owes(player) && isOn(p))
                ? waited + 1 : 0;
        offBridge = bridge != null && target != null && !bridge.near(target.getX(), target.getZ()) ? offBridge + 1 : 0;
        if (offBridge == CALLS_AFTER && round() != ClavoRound.SEATED) {
            ClavoBridge.left(this);
        }
        super.customServerAiStep();
        ClavoMind mind = clavo();
        if (mind.round() != told) {
            told = mind.round();
            failures = 0;
            passed(mind.earned());
        } else if (mind.failures() > failures) {
            failures = mind.failures();
            RivalSounds.play(this, SoundEvents.VINDICATOR_CELEBRATE, 0.8F, 1.45F);
            ClavoBridge.missed(this, told, failures);
        }
        giveBack();
    }

    private void passed(boolean earned) {
        if (duelist != null) {
            ClavoBridge.passed(this, told, earned);
        }
    }

    // ---- The duel

    @Override
    protected void onDuel(LivingEntity target, long now) {
        ClavoMind mind = clavo();
        if (target instanceof ServerPlayer player && player != duelist) {
            // Somebody who joins in goes on with the duel that there is.
            if (duelist == null) {
                told = ClavoBridge.roundOf(player);
                failures = 0;
                mind.begin(told, now);
                settleAt(home() == null ? position() : home());
            }
            duelist = player;
            if (!lent.contains(player)) {
                Gifts.lend(player, List.of(Gift.BREAK));
                lent.add(player);
            }
            ClavoBridge.began(this);
        }
        if (target instanceof ServerPlayer player && player.isAlive() && player.getHealth() <= LEAST && spared == null) {
            spared = player;
            sparedAt = tickCount;
            mind.mercy(now);
            Strikes.of(this).cut();
            RivalSounds.play(this, SoundEvents.ARMOR_EQUIP_IRON.value(), 1, 0.7F);
            ClavoBridge.spared(this);
        }
    }

    private void giveBack() {
        if (spared == null || tickCount - sparedAt < GIVES_AFTER) {
            return;
        }
        if (spared.isAlive() && spared.level() == level()) {
            spared.heal(GIVES_BACK);
            ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, spared.getX(), spared.getY() + 1.2, spared.getZ(), 6, 0.35, 0.4, 0.35, 0);
            RivalSounds.play(this, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 1.2F);
        }
        spared = null;
    }

    /** Somebody has left, or it is over: he is as he was, and what he had lent goes back. */
    @Override
    protected void recover() {
        super.recover();
        forgetDuel();
    }

    private void forgetDuel() {
        duelist = null;
        spared = null;
        offBridge = 0;
        lent.forEach(Gifts::giveBack);
        lent.clear();
    }

    @Override
    protected void onStance(Stance stance) {
        switch (stance) {
            case STARING -> ClavoBridge.met(this);
            case BOASTING -> RivalSounds.play(this, SoundEvents.VINDICATOR_CELEBRATE, 1, 1.2F);
            case BROKEN -> ClavoBridge.broken(this);
            case SITTING -> {
                RivalSounds.play(this, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.2F, 0.6F);
                RivalSounds.play(this, SoundEvents.ANVIL_LAND, 0.25F, 1.5F);
                settleAt(position());
                ready(false); // Whoever comes now has to be told who he is first.
                ClavoBridge.seated(this);
            }
            default -> {
            }
        }
    }

    @Override
    public void onDucked(ServerPlayer by) {
        clavo().ducked();
    }

    /** Where nobody can raise a guard, stepping out at the last moment is worth a parry (saga design, enemies, 9). */
    @Override
    public void onAnswered(ServerPlayer by, boolean stepped) {
        ClavoRound round = clavo().round();
        if (stepped && !GuardConfig.guard().enabled() && (round == ClavoRound.ON_TIME || round == ClavoRound.FINISH)) {
            boolean stood = posture() > 0;
            int ticks = clavo().parried(level().getGameTime(), Parry.PERFECT);
            Open.set(this, Math.max(ticks, GuardConfig.guard().staggerTicks()), false);
            if (stood && ticks > 0) {
                RivalSounds.broken(this);
            }
        }
    }

    // ---- Nobody dies here

    /** Out of the duel nothing touches him, and in it only whoever fights him does. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (!fighting() || round() == ClavoRound.SEATED || !(source.getEntity() instanceof Player))) {
            return true;
        }
        return super.isInvulnerableTo(source);
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return fighting() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !fighting() && source.getEntity() instanceof ServerPlayer player) {
            ClavoBridge.struckFromAfar(this, player);
        }
        return super.hurt(source, amount);
    }

    /** After armour and before the health goes: neither can he kill nor can he be killed, except by a command. */
    static void onDamage(LivingDamageEvent.Pre event) {
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        LivingEntity who = event.getEntity();
        if (who instanceof Clavo) {
            event.setNewDamage(Mth.clamp(event.getNewDamage(), 0, Math.max(0, who.getHealth() - ClavoMind.HEALTH_LEFT)));
        } else if (event.getSource().getEntity() instanceof Clavo clavo) {
            clavo.landed = true;
            spare(event);
        } else if (event.getSource().is(DamageTypeTags.IS_FALL) && ClavoBridge.body().filter(clavo -> clavo.lent.contains(who)).isPresent()) {
            spare(event); // Off his bridge, in the middle of the duel.
        }
    }

    private static void spare(LivingDamageEvent.Pre event) {
        LivingEntity who = event.getEntity();
        event.setNewDamage(Mth.clamp(event.getNewDamage(), 0, Math.max(0, who.getHealth() + who.getAbsorptionAmount() - LEAST)));
    }

    /** Never asked for: he is not defeated. */
    @Override
    public EmberSource prize() {
        return EmberSource.KNIGHT;
    }

    @Override
    protected void reward(ServerPlayer winner) {
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        forgetDuel();
        super.remove(reason);
    }

    // ---- What is heard and seen of him

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.YELLOW;
    }

    /** A cow bell where the others have a deep one. */
    @Override
    protected void greets(ServerPlayer player) {
        player.playNotifySound(SoundEvents.NOTE_BLOCK_COW_BELL.value(), SoundSource.HOSTILE, 1.4F, 0.7F);
        RivalSounds.play(this, SoundEvents.VINDICATOR_CELEBRATE, 1, 1.35F);
    }

    /** As a {@link RuneKnight}: everybody is told of each tick of his step, and nobody sees it late. */
    @Override
    public void onBlowTick(Blow blow, int elapsed) {
        if (ServerConfig.newCore() && elapsed > blow.windup() - Blow.STEP_TICKS && elapsed <= blow.windup()) {
            hasImpulse = true;
        }
        // Whoever rolls past him, or a little short of him, has done what he asks as much as who is right under the sword.
        if (elapsed == 1) {
            low = false;
            landed = false;
        }
        low |= elapsed > blow.windup() - Roll.LOW_TICKS - ABOUT && elapsed <= blow.windup() + ABOUT && getTarget() instanceof ServerPlayer player
                && player.closerThan(this, blow.shape().reach() + 3) && player.getBbHeight() < BlowShape.HIGH_SWEEP * player.getScale();
        if (elapsed == blow.windup() + ABOUT && low && !landed && round() == ClavoRound.UNDER) {
            clavo().ducked();
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        FoeMove move = ServerConfig.newCore() ? FoeMove.of(this) : null;
        super.lerpTo(x, y, z, yRot, xRot, move != null && !move.staggered() ? 1 : steps);
    }

    @Override
    protected void onDraw() {
        RivalSounds.drawSword(this);
    }

    @Override
    public void onBlowStart(Blow blow) {
        RivalSounds.play(this, SoundEvents.VINDICATOR_AMBIENT, 0.8F, 1.35F);
    }

    @Override
    public SoundEvent blowSound(Blow blow) {
        return SoundEvents.ARMOR_EQUIP_CHAIN.value();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_CELEBRATE;
    }

    /** One of his boots is loose. */
    @Override
    protected SoundEvent stepSound() {
        return SoundEvents.COPPER_STEP;
    }

    @Override
    public float getVoicePitch() {
        return 1.25F + random.nextFloat() * 0.15F;
    }

    /** Turns to whoever he talks to. */
    void faces(Vec3 at) {
        float yaw = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(yaw);
        yHeadRot = yaw;
        yBodyRot = yaw;
    }
}
