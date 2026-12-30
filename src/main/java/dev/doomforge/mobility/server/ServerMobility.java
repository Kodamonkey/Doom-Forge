package dev.doomforge.mobility.server;

import dev.doomforge.anim.net.AnimNetwork;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.ComboState;
import dev.doomforge.combat.core.Footwork;
import dev.doomforge.combat.server.ServerForms;
import dev.doomforge.combat.server.ServerPlunge;
import dev.doomforge.config.PlungeConfig;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.FactsReader;
import dev.doomforge.mobility.LowBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityClips;
import dev.doomforge.mobility.RollSounds;
import dev.doomforge.mobility.WallFinder;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Flag;
import dev.doomforge.mobility.core.Heading;
import dev.doomforge.mobility.core.JumpGrace;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityRules;
import dev.doomforge.mobility.core.MobilityService;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.MobilityTuning;
import dev.doomforge.mobility.core.RejectReason;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.core.StanceRules;
import dev.doomforge.mobility.core.Wall;
import dev.doomforge.mobility.core.WallJump;
import dev.doomforge.mobility.net.MobilityRejectedPayload;
import dev.doomforge.path.Deeds;
import dev.doomforge.path.core.Deed;
import dev.doomforge.saga.Doing;
import dev.doomforge.stamina.Stamina;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server authority over mobility requests (design 7.4). */
public final class ServerMobility {
    /** Extra blocks a wall may be away: here the player can be a tick behind where their client had them. */
    private static final double WALL_SLACK = 0.25;

    private ServerMobility() {
    }

    /** @param dir where a dash goes, or the way out of the wall of a wall jump */
    public static Decision request(ServerPlayer player, MobilityMove move, Dir dir, int flight) {
        Dir clean = DashMath.sanitize((float) dir.x(), (float) dir.z());
        MobilityState state = MobilityAttachments.state(player);
        MobilityTuning tuning = ServerConfig.tuning();
        if (move == MobilityMove.DASH || move.onlyOnGround()) {
            ServerForms.cutShort(player);
        }
        MobilityFacts facts = FactsReader.read(player);
        if (move == MobilityMove.DASH && state.plunging() && ServerConfig.newCore()) {
            facts = facts.unlocked();
        }
        if (move == MobilityMove.WALL_JUMP) {
            facts = facts.withWall(WallJump.pick(WallFinder.around(player, tuning.moves().wallReach() + WALL_SLACK),
                    state.lastWall(), new Dir(-clean.x(), -clean.z())));
        }
        if (move.ofTheHands()) {
            facts = ServerLedge.look(player, move, clean, facts);
        }
        Wall edge = move == MobilityMove.LEDGE_JUMP && state.grip().held() != null ? state.grip().held().wall() : null;
        boolean unfit = move == MobilityMove.PLUNGE && !ServerPlunge.mayStart(player)
                || move.onlyOnGround() && !ServerConfig.newCore();
        boolean tires = !move.onlyOnGround() || StanceRules.of(move.stance()).tires();
        Decision decision = unfit ? Decision.reject(RejectReason.BAD_STATE)
                : MobilityService.request(move, state, facts, tuning,
                        amount -> tires ? Stamina.spend(player, amount) : Stamina.take(player, amount));
        if (ServerConfig.newCore() && move.onlyOnGround()) {
            CombatAttachments.data(player).feet.asked(move.stance(), player.level().getGameTime(), tuning.serverTimingSlack());
        }
        if (!decision.accepted()) {
            // The client already took the cost off its own bar.
            Stamina.sync(player);
            reject(player, move, decision.reason(), flight);
            return decision;
        }
        Doing.moves(player, move);
        float fallen = player.fallDistance;
        player.resetFallDistance();
        // Minecraft lets the server's copy of a player fall on its own before putting it back where the client
        // says. Without this it would keep gathering speed, touch the ground far below and end the flight.
        fallSpeed(player, switch (move) {
            case DOUBLE_JUMP -> tuning.doubleJumpVelocity();
            case DASH -> facts.has(Flag.GROUNDED) ? player.getDeltaMovement().y : 0;
            case ROLL, SLIDE -> player.getDeltaMovement().y;
            case WALL_JUMP, LEDGE_JUMP -> tuning.moves().wallJumpUp();
            case LEDGE, CLIMB_UP, VAULT -> 0;
            case GLIDE -> -tuning.moves().glideFall();
            case PLUNGE -> -PlungeConfig.tuning().speed();
        });
        // playSound(player, ...) excludes that player: they hear it from client prediction.
        // sendParticles reaches every nearby player, including this one.
        ServerLevel level = player.serverLevel();
        switch (move) {
            case DOUBLE_JUMP -> {
                AnimNetwork.show(player, MobilityClips.DOUBLE_JUMP, false);
                sound(player, SoundEvents.PHANTOM_FLAP, 0.4F, 1.5F);
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(),
                        6, 0.2, 0.05, 0.2, 0.02);
            }
            case DASH -> {
                CombatAttachments.data(player).dashed(player.position(), clean);
                int push = tuning.dashTicks();
                AnimNetwork.show(player, MobilityClips.dash(Heading.of(player.getYRot(), clean)), push,
                        MobilityClips.dashDuration(push));
                sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.4F);
                level.sendParticles(ParticleTypes.POOF,
                        player.getX() - clean.x() * 0.6, player.getY() + 0.5, player.getZ() - clean.z() * 0.6,
                        8, 0.2, 0.3, 0.2, 0.02);
            }
            case WALL_JUMP -> {
                kickOff(player, facts.wall());
                Deeds.done(player, Deed.WALL_JUMP);
            }
            case LEDGE_JUMP -> kickOff(player, edge);
            case LEDGE, CLIMB_UP, VAULT -> ServerLedge.begins(player, move);
            case GLIDE -> {
                sound(player, SoundEvents.PHANTOM_FLAP, 0.5F, 0.7F);
                Deeds.done(player, Deed.GLIDE);
            }
            case PLUNGE -> ServerPlunge.start(player, fallen);
            case SLIDE -> {
                AnimNetwork.show(player, MobilityClips.SLIDE, false);
                RollSounds.play(player);
            }
            case ROLL -> {
                AnimNetwork.show(player, MobilityClips.roll(Heading.of(player.getYRot(), clean)), false);
                RollSounds.play(player);
            }
        }
        if (ServerConfig.newCore()) {
            CombatData data = CombatAttachments.data(player);
            data.moved(move, level.getGameTime(), tuning.dashTicks(), tuning.serverTimingSlack());
            if (move == MobilityMove.PLUNGE) {
                state.rested();
            }
            hold(player);
        }
        return decision;
    }

    /** What the feet do, for the box and for everybody who sees this player, now or later. */
    private static void hold(ServerPlayer player) {
        long now = player.level().getGameTime();
        MobilityAttachments.stand(player, MobilityAttachments.count(player, now));
        Footwork feet = CombatAttachments.data(player).feet;
        LowBody.set(player, feet.low(now) || feet.squeezes(now) && LowBody.inGap(player));
    }

    static void fallSpeed(ServerPlayer player, double y) {
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, y, v.z);
    }

    private static void kickOff(ServerPlayer player, Wall wall) {
        AnimNetwork.show(player, MobilityClips.wallJump(Heading.of(player.getYRot(), wall.normal())), false);
        ServerLevel level = player.serverLevel();
        BlockPos pos = WallFinder.block(player, wall);
        BlockState block = level.getBlockState(pos);
        SoundType type = block.getSoundType(level, pos, player);
        sound(player, type.getHitSound(), 0.7F * type.getVolume(), 0.8F * type.getPitch());
        sound(player, SoundEvents.PHANTOM_FLAP, 0.3F, 1.8F);
        if (!block.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block),
                    wall.nx() == 0 ? player.getX() : wall.plane() / 16.0 + wall.nx() * 0.05, player.getY() + 0.4,
                    wall.nz() == 0 ? player.getZ() : wall.plane() / 16.0 + wall.nz() * 0.05,
                    10, 0.12, 0.15, 0.12, 0.05);
        }
    }

    /** With the new core, the client says that the player jumped just off an edge: the same as any other jump. */
    public static void jumpLate(ServerPlayer player) {
        if (ServerConfig.newCore() && !player.onGround() && JumpGrace.believed(MobilityAttachments.state(player).airTicks(),
                CombatAttachments.data(player).feet.jumping(), ServerConfig.tuning().serverTimingSlack())) {
            player.jumpFromGround(); // As Minecraft does for one that leaves the ground. It comes to onJump.
        }
    }

    /** The client gave the player the extra speed already; this shows it to the others. */
    public static void onJump(LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CombatAttachments.data(player).jumped(player.level().getGameTime());
        MobilityTuning tuning = ServerConfig.tuning();
        if (MobilityAttachments.state(player).jumped(player.level().getGameTime(), tuning, tuning.serverTimingSlack())
                && tuning.moves().dashJumpFactor() > 1) {
            AnimNetwork.show(player, MobilityClips.DASH_JUMP, false);
            sound(player, SoundEvents.PHANTOM_FLAP, 0.4F, 1.15F);
            player.serverLevel().sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.1, player.getZ(),
                    8, 0.25, 0.05, 0.25, 0.03);
        }
    }

    /** Once per tick: the wings spend stamina and take the fall away for as long as they are open. */
    public static void tick(ServerPlayer player) {
        ServerPlunge.tick(player);
        MobilityState state = MobilityAttachments.state(player);
        long now = player.level().getGameTime();
        Footwork feet = CombatAttachments.data(player).feet;
        if (feet.stance(now) != Stance.NONE) {
            feet.check(FactsReader.read(player), state.airTicks(), now);
        }
        ServerLedge.tick(player);
        hold(player);
        if (state.gliding()) {
            CombatData data = CombatAttachments.data(player);
            boolean struck = data.combo.active() && data.combo.hitStart() > state.glidingSince()
                    || data.form.active() && data.form.startedAt() > state.glidingSince();
            boolean keeps = MobilityRules.keepsGliding(FactsReader.read(player), struck);
            // Without a sync: the client counts the same, and Stamina corrects it once a second.
            if (keeps && Stamina.state(player).spend(ServerConfig.tuning().moves().glideCostPerTick(), Stamina.tuning(player))) {
                player.resetFallDistance();
                fallSpeed(player, -ServerConfig.tuning().moves().glideFall());
                player.connection.aboveGroundTickCount = 0; // Not a cheater: these wings are allowed.
            } else {
                state.stopGliding();
                Stamina.sync(player);
                reject(player, MobilityMove.GLIDE, keeps ? RejectReason.NO_STAMINA : RejectReason.BAD_STATE, state.flight());
            }
        }
        if (player.getData(MobilityAttachments.GLIDING) != state.gliding()) {
            player.setData(MobilityAttachments.GLIDING, state.gliding());
        }
    }

    /** Closes the wings. Also for whatever else must not happen while gliding. */
    public static void stopGliding(ServerPlayer player) {
        MobilityAttachments.state(player).stopGliding();
    }

    static void reject(ServerPlayer player, MobilityMove move, RejectReason reason, int flight) {
        MobilityState state = MobilityAttachments.state(player);
        PacketDistributor.sendToPlayer(player, new MobilityRejectedPayload(
                move, reason, flight, state.airJumpsUsed(), state.airDashesUsed(), state.wallJumpsUsed()));
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS,
                volume, pitch);
    }
}
