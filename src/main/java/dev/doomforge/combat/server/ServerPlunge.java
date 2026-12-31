package dev.doomforge.combat.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatClips;
import dev.doomforge.combat.CombatDamage;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.CombatFacts;
import dev.doomforge.combat.CombatParticles;
import dev.doomforge.combat.CombatSounds;
import dev.doomforge.combat.CombatWeapons;
import dev.doomforge.combat.Plunge;
import dev.doomforge.combat.StrikeTargets;
import dev.doomforge.combat.core.PlungeTuning;
import dev.doomforge.combat.core.StrikeMath;
import dev.doomforge.config.PlungeConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.SenseHooks;
import dev.doomforge.foe.Stagger;
import dev.doomforge.foe.core.BlowKind;
import dev.doomforge.foe.core.BlowResult;
import dev.doomforge.foe.core.Noise;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.core.Deed;
import dev.doomforge.saga.Doing;
import dev.doomforge.saga.Doing.What;
import dev.doomforge.saga.core.Act;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.server.ServerEdge;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/** Server side of the plunge. {@code ServerMobility} decides whether it starts, like any other move. */
public final class ServerPlunge {
    /** Ticks held by something in the air before it is given up. */
    private static final int PATIENCE = 10;
    /** Someone this near the feet has been landed on, whoever they are; further away only rivals are hurt. */
    private static final double UNDERFOOT = 0.7;
    private static final int DUST = 32;

    private ServerPlunge() {
    }

    /** What the mobility rules do not know: the weapon, the look and the air below. */
    public static boolean mayStart(ServerPlayer player) {
        // A press means that whatever was being charged is over.
        SorceryAttachments.charge(player).clear();
        long now = player.level().getGameTime();
        PlungeTuning tuning = PlungeConfig.tuning();
        boolean struck = ServerConfig.newCore() && CombatAttachments.data(player).combo.air().struck();
        return ServerConfig.combat().enabled() && !struck // A flight gives strikes or a plunge.
                && !Plunge.busy(CombatFacts.read(player, ServerCombat.holdingSpell(player, now), now))
                && tuning.allows(player.getXRot(), Plunge.clearBelow(player, tuning.clearanceFor(true)));
    }

    /** @param fallen blocks already fallen */
    public static void start(ServerPlayer player, float fallen) {
        player.resetLastActionTime();
        MobilityAttachments.state(player).startPlunge(player.getY(), fallen);
        CombatData data = CombatAttachments.data(player);
        data.combo.cancel();
        data.plungedThrough.clear();
        data.plungeWore = false;
        data.plungeConnected = false;
        AnimNetwork.show(player, CombatClips.PLUNGE, false);
        soundToOthers(player, Plunge.DIVE);
    }

    /** Once per tick, after the player has moved. */
    public static void tick(ServerPlayer player) {
        MobilityState state = MobilityAttachments.state(player);
        if (!state.plunging()) {
            return;
        }
        // Water deep enough to be in it a tick before the ground takes the blow away too.
        if (Plunge.broken(player)) {
            giveUp(player);
            return;
        }
        if (player.onGround()) {
            land(player);
            return;
        }
        strikeThrough(player);
        if (state.plungeStuck(player.getY(), PATIENCE)) {
            giveUp(player);
        } else {
            // The server's copy of the player falls on its own too: see ServerMobility.request.
            player.setDeltaMovement(player.getDeltaMovement().x, -PlungeConfig.tuning().speed(), player.getDeltaMovement().z);
            player.connection.aboveGroundTickCount = 0;
        }
    }

    /** The player touches the ground. True if this fall was a plunge, which hurts whoever is below and not the player. */
    public static boolean landed(ServerPlayer player) {
        MobilityState state = MobilityAttachments.state(player);
        if (state.plunging()) {
            if (Plunge.broken(player)) {
                giveUp(player);
            } else {
                land(player);
            }
            return true;
        }
        long now = player.level().getGameTime();
        return state.recovering(now) || CombatAttachments.data(player).feet.plunges(now); // Already seen by tick(), a moment before the packet.
    }

    /** Network entry point: the client was held by something and has given it up. The fall itself stays as it is. */
    public static void onGivenUp(ServerPlayer player) {
        MobilityState state = MobilityAttachments.state(player);
        if (state.plunging()) {
            Plunge.giveUp(player);
            AnimNetwork.stop(player, CombatClips.PLUNGE);
        }
    }

    private static void giveUp(ServerPlayer player) {
        Plunge.giveUp(player);
        player.resetFallDistance();
        AnimNetwork.stop(player, CombatClips.PLUNGE);
    }

    private static void land(ServerPlayer player) {
        PlungeTuning tuning = PlungeConfig.tuning();
        MobilityState state = MobilityAttachments.state(player);
        CombatData data = CombatAttachments.data(player);
        long now = player.level().getGameTime();
        strikeThrough(player);
        float share = tuning.share(state.plungeFallen(player.getY()));
        Plunge.land(player, data, now);
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        AnimNetwork.stop(player, CombatClips.PLUNGE);
        AnimNetwork.show(player, CombatClips.PLUNGE_LANDING, false);
        Plunge.LANDING.forEach(cue -> soundToOthers(player, cue));
        dust(player.serverLevel(), player.position(), tuning.radius());
        SenseHooks.noise(player, Noise.PLUNGE); // Not in LivingFallEvent: tick() may see the ground first, and then there is none.
        // The weapon in hand may have changed on the way down, and then there is nothing to strike with.
        if (!CombatWeapons.isComboWeapon(player.getMainHandItem())) {
            return;
        }
        Doing.goesOn(player, What.PLUNGE, Act.Kind.PLUNGE);
        // Everybody around the feet.
        Vec3 feet = player.position().add(0, 0.2, 0);
        strike(player, tuning, share, player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(feet, feet).inflate(tuning.radius()),
                e -> !data.plungedThrough.contains(e.getId()) && reaches(player, e, feet, tuning)));
        Trophies.shakeGround(player);
    }

    /** Rivals in the air that the fall has gone through since the last tick. Those on the ground wait for the landing. */
    private static void strikeThrough(ServerPlayer player) {
        MobilityState state = MobilityAttachments.state(player);
        double fallen = state.plungeLastY() - player.getY();
        if (fallen <= 0 || !CombatWeapons.isComboWeapon(player.getMainHandItem())) {
            return;
        }
        Set<Integer> struck = CombatAttachments.data(player).plungedThrough;
        List<LivingEntity> crossed = player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().expandTowards(0, fallen, 0), e -> !e.onGround() && !struck.contains(e.getId())
                        && StrikeTargets.canStrike(player, e) && !StrikeTargets.isFriend(player, e) && Blows.isRival(player, e));
        if (!crossed.isEmpty()) {
            crossed.forEach(e -> struck.add(e.getId()));
            Doing.goesOn(player, What.PLUNGE, Act.Kind.PLUNGE);
            PlungeTuning tuning = PlungeConfig.tuning();
            strike(player, tuning, tuning.share(state.plungeFallen(player.getY())), crossed);
        }
    }

    /** Hurts them, the nearest to the feet first. */
    private static void strike(ServerPlayer player, PlungeTuning tuning, float share, List<LivingEntity> targets) {
        ServerLevel level = player.serverLevel();
        Vec3 feet = player.position().add(0, 0.2, 0);
        targets.sort(Comparator.comparingDouble(e -> e.getBoundingBox().distanceToSqr(feet)));
        ItemStack weapon = player.getMainHandItem();
        DamageSource source = CombatDamage.strike(level, player);
        float damage = StrikeMath.shareOf((float) player.getAttributeValue(Attributes.ATTACK_DAMAGE), share) + ServerEdge.bonus(player);
        LivingEntity firstHurt = null;
        float healthTaken = 0;
        boolean rival = false;
        long now = level.getGameTime();
        float crushed = targets.isEmpty() || !player.onGround() ? -1
                : ServerSilence.crushes(player, CombatAttachments.data(player), targets.getFirst(), now);
        if (crushed >= 0) {
            firstHurt = targets.getFirst();
            healthTaken = crushed;
            Doing.reaches(player, What.PLUNGE, firstHurt);
        }
        for (LivingEntity target : targets) {
            if (target == firstHurt && crushed >= 0) {
                continue;
            }
            // Fires the attack event, so protection mods can refuse this target.
            if (!CommonHooks.onPlayerAttackTarget(player, target)) {
                continue;
            }
            float base = target == targets.getFirst() ? damage + weapon.getItem().getAttackDamageBonus(target, damage, source) : damage;
            float amount = EnchantmentHelper.modifyDamage(level, weapon, target, source, base);
            if (amount <= 0) {
                continue;
            }
            BlowResult answer = Blows.ask(player, target, BlowKind.PLUNGE, 0, false);
            if (answer == BlowResult.PARRIED) {
                break;
            }
            if (answer != BlowResult.LANDS) {
                continue;
            }
            float taken = StrikeExecutor.wound(player, target, source, amount, tuning.knockback(),
                    player.getX() - target.getX(), player.getZ() - target.getZ(), tuning.staggerTicks(), true);
            if (taken < 0) {
                continue;
            }
            if (Blows.shakes(target)) {
                Stagger.open(target);
            }
            rival |= Blows.isRival(player, target);
            Doing.reaches(player, What.PLUNGE, target);
            healthTaken += taken;
            firstHurt = firstHurt == null ? target : firstHurt;
        }
        if (firstHurt == null) {
            return;
        }
        CombatData data = CombatAttachments.data(player);
        CombatSounds.CRITICAL_HIT.play(level, player.position());
        player.awardStat(Stats.DAMAGE_DEALT, Math.round(healthTaken * 10.0F));
        if (!data.plungeWore) {
            data.plungeWore = true;
            StrikeExecutor.wearWeapon(player, weapon, firstHurt);
            Trophies.connected(player);
            Deeds.done(player, Deed.PLUNGE);
            player.causeFoodExhaustion(0.1F);
        }
        if (rival && !data.plungeConnected) {
            data.plungeConnected = true;
            data.streak.connect(level.getGameTime(), ServerGuard.critical(player));
            ServerCombat.showStreak(player);
        }
    }

    private static boolean reaches(ServerPlayer player, LivingEntity e, Vec3 feet, PlungeTuning tuning) {
        double distance = Math.sqrt(e.getBoundingBox().distanceToSqr(feet));
        return tuning.reaches(distance) && StrikeTargets.canStrike(player, e) && !StrikeTargets.isFriend(player, e)
                && (distance <= UNDERFOOT || Blows.isRival(player, e))
                && (player.hasLineOfSight(e)
                        || StrikeTargets.clear(player, player.getEyePosition(), e.getBoundingBox().getCenter()));
    }

    /** The ground jumps: pieces of it in a ring that opens, and a few sparks where the point went in. */
    private static void dust(ServerLevel level, Vec3 at, double radius) {
        BlockPos below = BlockPos.containing(at.x, at.y - 0.2, at.z);
        BlockState floor = level.getBlockState(below);
        for (int i = 0; i < DUST; i++) {
            double angle = 2 * Math.PI * (i + level.random.nextDouble()) / DUST;
            double x = Math.cos(angle);
            double z = Math.sin(angle);
            double out = radius * (0.35 + 0.25 * level.random.nextDouble());
            if (floor.getRenderShape() != RenderShape.INVISIBLE) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor), at.x + x * out, at.y + 0.1,
                        at.z + z * out, 0, x * 1.6, 1.4 + level.random.nextDouble(), z * 1.6, 0.15);
            }
            if (i % 4 == 0) {
                level.sendParticles(ParticleTypes.POOF, at.x + x * radius * 0.7, at.y + 0.05, at.z + z * radius * 0.7, 0, x, 0.05, z, 0.12);
            }
        }
        level.sendParticles(CombatParticles.SPARK.get(), at.x, at.y + 0.15, at.z, 14, 0.15, 0.05, 0.15, 0.3);
    }

    /** The player hears it from their own client. */
    private static void soundToOthers(ServerPlayer player, CombatSounds.Cue cue) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), cue.sound(), SoundSource.PLAYERS,
                cue.volume(), cue.pitch());
    }
}
