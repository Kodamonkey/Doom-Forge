package dev.doomforge.rival;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatParticles;
import dev.doomforge.config.SwornConfig;
import dev.doomforge.foe.GroundWave;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.Strikes;
import dev.doomforge.foe.core.Blow;
import dev.doomforge.foe.core.FoeRank;
import dev.doomforge.foe.core.WaveRing;
import dev.doomforge.progress.ProgressRegistry;
import dev.doomforge.progress.core.EmberSource;
import dev.doomforge.progress.core.Seal;
import dev.doomforge.rival.core.KnightTuning;
import dev.doomforge.rival.core.Mind;
import dev.doomforge.rival.core.Moods;
import dev.doomforge.rival.core.OrenBlows;
import dev.doomforge.rival.core.OrenMind;
import dev.doomforge.rival.core.OrenTuning;
import dev.doomforge.rival.core.Stance;
import dev.doomforge.story.net.LinePayload;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Sworn, in his bastion (first version design, section 12). A duel of honour: he salutes, he leaves whoever is
 * getting up alone, and once he is badly hurt he swears that it ends here.
 */
public class Oren extends RuneKnight implements Guardian {
    /** Twice the height of a rune knight would be too much for his door. */
    public static final double SCALE = 1.22;
    /** Ticks in which he dies. */
    public static final int DIES = 56;
    /** When his knee meets the ground, dying. */
    private static final int KNEELS = 14;
    /** Of the salute, how much goes by before his guard is up. */
    private static final int LAST_OF_SALUTE = 12;
    /** Just come back to life, or into the world. */
    private static final int NEWCOMER = 100;
    private static final int RUNES_EVERY = 3;
    /** Ticks to read what his oath changes. */
    private static final int ADVICE = 80;
    /** The game time at which the oath ends; 0 without one. */
    private static final EntityDataAccessor<Long> OATH_UNTIL = SynchedEntityData.defineId(Oren.class, EntityDataSerializers.LONG);

    @Nullable
    private Arena arena;
    /** Of the oath he was saved with, until he has a mind to put it in. */
    private int oathLeft;
    private int oathWait;

    public Oren(EntityType<? extends Oren> type, Level level) {
        super(type, level);
        xpReward = 100;
    }

    static AttributeSupplier.Builder attributes() {
        return Rival.attributes(OrenTuning.defaults().knight().body()).add(Attributes.SCALE, SCALE)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    public FoeRank rank() {
        return FoeRank.GUARDIAN;
    }

    @Override
    protected KnightTuning tuning() {
        return SwornConfig.oren().knight();
    }

    @Override
    protected Mind createMind(long now) {
        OrenMind mind = new OrenMind(SwornConfig.oren(), random::nextFloat, now);
        mind.restore(oathLeft, oathWait, now);
        return mind;
    }

    private OrenMind oren() {
        return (OrenMind) mind();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OATH_UNTIL, 0L);
    }

    /** Ticks left of his oath, on either side; 0 without one. */
    public final int oathLeft() {
        return (int) Math.clamp(entityData.get(OATH_UNTIL) - level().getGameTime(), 0, 72_000);
    }

    public final boolean sworn() {
        return oathLeft() > 0;
    }

    /** With the banner, the sword and what he lights up around him. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(4.5, 1.6, 4.5);
    }

    // His place.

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
        return EmberSource.OREN;
    }

    @Override
    protected BossEvent.BossBarColor barColor() {
        return BossEvent.BossBarColor.YELLOW;
    }

    // The duel.

    /** The sword goes up before his face while the bell still sounds. */
    @Override
    protected int drawsAfter() {
        return Math.max(1, SwornConfig.salute() - LAST_OF_SALUTE);
    }

    @Override
    protected void onDuel(LivingEntity target, long now) {
        boolean down = Stagger.active(target) || target instanceof ServerPlayer player
                && (player.tickCount < NEWCOMER || CombatAttachments.data(player).guard.broken(now));
        oren().told(getHealth() / getMaxHealth(), down);
    }

    @Override
    protected void onStance(Stance stance) {
        super.onStance(stance);
        if (stance == Stance.STARING) {
            RivalSounds.play(this, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.2F, 0.6F);
        }
    }

    @Override
    protected void onDraw() {
        RivalSounds.play(this, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5F);
        RivalSounds.play(this, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.35F, 1.2F);
    }

    @Override
    public void onBlowStart(Blow blow) {
        if (blow.id().equals(OrenBlows.OATH)) {
            RivalSounds.play(this, SoundEvents.BELL_BLOCK, 2, 0.5F);
            RivalSounds.play(this, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.4F, 0.6F);
        }
    }

    /** The runes run down the blade to where it is going to go in, and a ring on the ground says how far it reaches. */
    @Override
    public void onBlowTick(Blow blow, int elapsed) {
        if (!blow.id().equals(OrenBlows.OATH) || elapsed > blow.windup() || !(level() instanceof ServerLevel level)) {
            return;
        }
        double reach = oren().numbers().oath().reach();
        if (elapsed % 2 == 0) {
            int points = 14;
            double turn = elapsed * 0.11;
            for (int i = 0; i < points; i++) {
                double a = turn + 2 * Math.PI * i / points;
                level.sendParticles(ProgressRegistry.EMBER.get(), getX() + Math.cos(a) * reach, getY() + 0.1,
                        getZ() + Math.sin(a) * reach, 1, 0, 0, 0, 0);
            }
        }
        if (elapsed % 10 == 0) {
            RivalSounds.play(this, SoundEvents.BELL_BLOCK, 1.2F, 0.5F + 0.012F * elapsed);
        }
    }

    @Override
    public void onBlowImpact(Blow blow, boolean hurt) {
        if (!blow.id().equals(OrenBlows.OATH) || !(level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        OrenTuning numbers = oren().numbers();
        oren().swear(now);
        showOath(now);
        Blow shock = OrenBlows.shock(numbers);
        GroundWave.start(level, this, position(), new WaveRing(numbers.oath().reach(), numbers.oath().speed()),
                ProgressRegistry.EMBER.get(), who -> {
                    if (who instanceof ServerPlayer || who == getTarget()) {
                        Strikes.harm(this, shock, who);
                    }
                });
        level.sendParticles(ProgressRegistry.EMBER.get(), getX(), getY() + 0.3, getZ(), 60, 0.4, 0.6, 0.4, 0.3);
        RivalSounds.play(this, SoundEvents.ANVIL_LAND, 1.2F, 0.5F);
        RivalSounds.play(this, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 1.6F, 0.5F);
        RivalSounds.play(this, SoundEvents.FIRECHARGE_USE, 1.2F, 0.5F);
        if (getTarget() instanceof ServerPlayer player) {
            // Where people speak, with something dark behind it: over his embers nobody could read it.
            LinePayload.say(player, Component.translatable("doomforge.oren.oath.swears"), Component.translatable("doomforge.oren.oath.message"),
                    ADVICE, null);
        }
    }

    /** Everybody sees whether he is under his oath: it is on his bar, too. */
    private void showOath(long now) {
        int left = oren().oathLeft(now);
        boolean shown = entityData.get(OATH_UNTIL) > 0;
        if (left > 0 != shown) {
            entityData.set(OATH_UNTIL, left > 0 ? now + left : 0L);
            dressBar(left > 0 ? BossEvent.BossBarColor.RED : barColor(), left > 0
                    ? Component.translatable("doomforge.oren.oath.bar", getDisplayName()) : getDisplayName());
            if (left == 0 && isAlive()) {
                RivalSounds.play(this, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.2F, 0.7F);
                RivalSounds.play(this, SoundEvents.FIRE_EXTINGUISH, 0.6F, 0.7F);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        long now = level().getGameTime();
        showOath(now);
        if (sworn() && tickCount % RUNES_EVERY == 0 && level() instanceof ServerLevel level) {
            level.sendParticles(ProgressRegistry.EMBER.get(), getX(), getY() + 1.1, getZ(), 2, 0.45, 0.7, 0.45, 0.02);
        }
    }

    @Override
    public float guardCost() {
        return sworn() ? oren().numbers().oath().guardTimes() : 1;
    }

    @Override
    public int onStagger(int ticks) {
        return oren().reels(ticks, level().getGameTime());
    }

    /** What the oath invites to has to be felt. */
    @Override
    public void onParried(ServerPlayer by) {
        super.onParried(by);
        if (sworn() && level() instanceof ServerLevel level) {
            Vec3 at = position().add(by.position()).scale(0.5).add(0, 1.3, 0);
            level.sendParticles(ProgressRegistry.EMBER.get(), at.x, at.y, at.z, 26, 0.15, 0.2, 0.15, 0.3);
            RivalSounds.play(this, SoundEvents.ANVIL_PLACE, 0.7F, 0.7F);
        }
    }

    /** While he stands most of it stays in his plate. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity by = source.getEntity();
        if (level().isClientSide || by == null || by == this || !isAlive()) {
            return super.hurt(source, amount);
        }
        float share = oren().takes(level().getGameTime());
        boolean hurt = super.hurt(source, amount * share);
        if (hurt && share < 1 && level() instanceof ServerLevel level) {
            Vec3 at = position().add(0, 1.5, 0).add(by.position().subtract(position()).normalize().scale(0.5));
            level.sendParticles(CombatParticles.SPARK.get(), at.x, at.y, at.z, 4, 0.1, 0.15, 0.1, 0.12);
        }
        return hurt;
    }

    /** The sound of his plate, and another one once it gives way. */
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return oren().takes(level().getGameTime()) < 1 ? SoundEvents.NETHERITE_BLOCK_HIT : SoundEvents.IRON_GOLEM_DAMAGE;
    }

    // His end.

    @Override
    protected void reward(ServerPlayer winner) {
    }

    @Override
    protected void onDefeat(ServerLevel level, @Nullable ServerPlayer winner) {
        entityData.set(OATH_UNTIL, 0L);
        Vigil.fallen(level, this, arena, prize(), Seal.OREN, "oath", winner);
    }

    /** On his knee, held up by the sword he cannot put down. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (deathTime == KNEELS) {
            RivalSounds.play(this, SoundEvents.ANVIL_LAND, 0.7F, 0.6F);
        }
        if (deathTime > KNEELS && deathTime % 2 == 0) {
            level.sendParticles(ProgressRegistry.EMBER.get(), getX(), getY() + 0.9, getZ(), 4, 0.35, 0.6, 0.35, 0.03);
        }
        if (deathTime >= DIES && !isRemoved()) {
            RivalSounds.play(this, SoundEvents.BELL_RESONATE, 1.2F, 0.5F);
            level.broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        Vigil.save(tag, arena);
        long now = level().getGameTime();
        tag.putInt("OathLeft", fighting() ? oren().oathLeft(now) : 0);
        tag.putInt("OathWait", oren().oathWait(now));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        arena = Vigil.read(tag);
        oathLeft = Math.max(0, tag.getInt("OathLeft"));
        oathWait = Math.max(0, tag.getInt("OathWait"));
    }
}
