package dev.doomforge.mobility.client;

import dev.doomforge.anim.client.AnimClock;
import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.CombatData;
import dev.doomforge.combat.core.Footwork;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.LooseBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.DashMath;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Flag;
import dev.doomforge.mobility.core.Grip;
import dev.doomforge.mobility.core.Ledge;
import dev.doomforge.mobility.core.LedgeMotion;
import dev.doomforge.mobility.core.LedgeRules;
import dev.doomforge.mobility.core.LedgeSearch;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.Solids;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.core.StanceRules;
import dev.doomforge.mobility.core.Vault;
import dev.doomforge.mobility.core.Wall;
import dev.doomforge.mobility.core.WallJump;
import dev.doomforge.mobility.net.LetGoPayload;
import dev.doomforge.ruin.RuinRegistry;
import dev.doomforge.sorcery.client.ClientSorcery;
import dev.doomforge.stamina.Stamina;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * With the new core and the gift of the loose body: the local player on an edge, going up from it, and over something
 * low. Nothing of it begins without the jump key. {@link ClientMobility} drives it.
 */
final class ClientLedge {
    /** Between two slips on the same smooth stone. */
    private static final int SLIP_EVERY = 12;

    /** Along the wall, from one hand on it to the next. */
    private static final int HAND_EVERY = 8;

    /** Ticks that the jump key has been down for. */
    private static int down;
    /** The key that took them up says nothing else until it is let go. */
    private static boolean spent;
    /** The server believes the hands are on an edge. */
    private static boolean told;
    private static Vault vault;
    private static Dir way = Dir.ZERO;
    private static Vec3 from = Vec3.ZERO;
    private static int slipped;
    /** What it means has been said to them. */
    private static boolean explained;

    private ClientLedge() {
    }

    static void reset() {
        down = 0;
        spent = false;
        told = false;
        vault = null;
        slipped = 0;
        explained = false;
    }

    /** It moves the player, and not the keys. */
    static boolean active() {
        return onIt(stance());
    }

    private static boolean onIt(Stance stance) {
        return stance == Stance.LEDGE || stance == Stance.CLIMB_UP || stance == Stance.VAULT;
    }

    private static Stance stance() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null || !ServerConfig.newCore() ? Stance.NONE : CombatAttachments.data(player).feet.stance(AnimClock.ticks());
    }

    /**
     * Before the other moves of the jump key.
     *
     * @return whether the key is taken, and means nothing else in this tick
     */
    static boolean takes(LocalPlayer player, Input input, MobilityFacts facts, boolean pressed, boolean held) {
        down = held ? down + 1 : 0;
        spent &= held && !pressed;
        if (slipped > 0) {
            slipped--;
        }
        CombatData data = CombatAttachments.data(player);
        Footwork feet = data.feet;
        long now = AnimClock.ticks();
        feet.check(facts, MobilityAttachments.state(player).airTicks(), now);
        Stance stance = feet.stance(now);
        if (stance == Stance.LEDGE) {
            hang(player, input, facts, pressed, ClientRoll.lost(), now);
            input.jumping = false;
            return true;
        }
        spent |= held && stance == Stance.CLIMB_UP;
        if (spent || stance == Stance.CLIMB_UP || stance == Stance.VAULT) {
            input.jumping = false;
            return true;
        }
        if (!held || !LooseBody.works(player)) {
            return false;
        }
        if (pressed && facts.has(Flag.GROUNDED)) {
            return passes(player, input, facts);
        }
        boolean pushes = input.forwardImpulse != 0 || input.leftImpulse != 0;
        if (!pressed && !(pushes && LedgeRules.heldTakes(player.getDeltaMovement().y, facts.has(Flag.STRIKING)))) {
            return false;
        }
        Dir wish = DashMath.direction(player.getYRot(), input.forwardImpulse, input.leftImpulse);
        return !facts.has(Flag.GROUNDED) && grabs(player, facts, wish, pressed);
    }

    private static boolean grabs(LocalPlayer player, MobilityFacts facts, Dir wish, boolean pressed) {
        Ledge ledge = LedgeSearch.find(LooseBody.blocks(player), player.getX(), player.getY(), player.getZ(),
                player.getDeltaMovement().y, wish, 0, MobilityAttachments.state(player).grip().last());
        if (ledge == null) {
            return false;
        }
        boolean smooth = LooseBody.smooth(player, ledge);
        if (smooth && pressed) {
            slip(player, ledge);
        }
        Wall wall = ledge.wall();
        boolean taken = ClientMobility.tryMove(player, MobilityMove.LEDGE, new Dir(-wall.nx(), -wall.nz()), facts.withLedge(ledge, smooth));
        told |= taken;
        return taken;
    }

    private static boolean passes(LocalPlayer player, Input input, MobilityFacts facts) {
        if (!player.isSprinting() || input.forwardImpulse <= 0) {
            return false;
        }
        Dir to = DashMath.direction(player.getYRot(), input.forwardImpulse, input.leftImpulse);
        Vault low = Vault.look(LooseBody.blocks(player), player.getX(), player.getY(), player.getZ(), to);
        if (low == null || !ClientMobility.tryMove(player, MobilityMove.VAULT, to, facts.withVault(low))) {
            return false;
        }
        vault = low;
        way = to;
        from = player.position();
        input.jumping = false;
        return true;
    }

    /** What the keys do on an edge. */
    private static void hang(LocalPlayer player, Input input, MobilityFacts facts, boolean pressed, boolean sneaks, long now) {
        CombatData data = CombatAttachments.data(player);
        Grip grip = MobilityAttachments.state(player).grip();
        Ledge ledge = grip.held();
        boolean fight = player.getData(MobilityAttachments.FOUGHT);
        if (ledge == null || sneaks || data.guard.stance() || ClientSorcery.holdingSpell() || !grip.lasts(fight, 0)
                || !Stamina.state(player).spend(StanceRules.of(Stance.LEDGE).upkeep().perTick(fight), Stamina.tuning(player))
                || !LedgeSearch.holds(LooseBody.blocks(player), ledge, player.getX(), player.getZ())) {
            letGo(player);
            return;
        }
        if (pressed && pushesOff(player, input, ledge.wall())) {
            ClientMobility.tryMove(player, MobilityMove.LEDGE_JUMP, ledge.wall().normal(), facts);
            told = false;
        } else if (data.feet.stanceAge(now) >= LedgeMotion.GRAB_TICKS && (pressed || down >= LedgeMotion.HOLD_TICKS)) {
            Wall wall = ledge.wall();
            if (ClientMobility.tryMove(player, MobilityMove.CLIMB_UP, new Dir(-wall.nx(), -wall.nz()), facts)) {
                told = false;
            }
        }
    }

    private static boolean pushesOff(LocalPlayer player, Input input, Wall wall) {
        if (input.forwardImpulse == 0 && input.leftImpulse == 0) {
            return false;
        }
        Dir to = DashMath.direction(player.getYRot(), input.forwardImpulse, input.leftImpulse);
        return to.x() * wall.nx() + to.z() * wall.nz() > 0.5;
    }

    private static void letGo(LocalPlayer player) {
        CombatAttachments.data(player).feet.endStance();
        MobilityAttachments.state(player).grip().letGo(player.level().getGameTime());
    }

    /** What the body does in this tick, after every other push had its say. */
    static void step(LocalPlayer player, Input input) {
        long now = AnimClock.ticks();
        CombatData data = CombatAttachments.data(player);
        MobilityState state = MobilityAttachments.state(player);
        Stance stance = data.feet.stance(now);
        int age = data.feet.stanceAge(now);
        if (stance != Stance.LEDGE) {
            state.grip().letGo(player.level().getGameTime());
            if (told) {
                told = false;
                PacketDistributor.sendToServer(new LetGoPayload());
            }
        }
        if (stance != Stance.VAULT) {
            vault = null;
        }
        if (!onIt(stance)) {
            return;
        }
        Vec3 at = player.position();
        switch (stance) {
            case LEDGE -> {
                Ledge ledge = state.grip().held();
                double across = ledge.wall().nx() != 0 ? at.x : at.z;
                int side = sidle(player, input, ledge);
                LedgeMotion.Step step = LedgeMotion.hang(ledge, age, at.y, across, side);
                if (side != 0 && age % HAND_EVERY == 0) {
                    LooseBody.soundOfTouch(player, LooseBody.block(player, ledge.wall(), ledge.top()));
                }
                player.setDeltaMovement(step.x(), step.y(), step.z());
            }
            case CLIMB_UP -> {
                LedgeMotion.Step step = LedgeMotion.climb(state.grip().last(), age, at.y);
                player.setDeltaMovement(step.x(), step.y(), step.z());
            }
            case VAULT -> {
                if (vault != null) {
                    double gone = (at.x - from.x) * way.x() + (at.z - from.z) * way.z();
                    double rise = vault.rise(at.y, gone);
                    player.setDeltaMovement(way.x() * Vault.SPEED, Double.isNaN(rise) ? player.getDeltaMovement().y : rise,
                            way.z() * Vault.SPEED);
                }
            }
            default -> {
            }
        }
        ClientMobility.holdStill(input);
        player.resetFallDistance();
    }

    /** To the right 1, to the left -1: along the wall, where the keys point, as long as there is edge. */
    private static int sidle(LocalPlayer player, Input input, Ledge ledge) {
        if (input.forwardImpulse == 0 && input.leftImpulse == 0) {
            return 0;
        }
        Dir to = DashMath.direction(player.getYRot(), input.forwardImpulse, input.leftImpulse);
        Dir right = LedgeMotion.right(ledge.wall());
        double along = to.x() * right.x() + to.z() * right.z();
        if (Math.abs(along) < 0.6) {
            return 0;
        }
        int side = along > 0 ? 1 : -1;
        double far = side * (LedgeMotion.SIDLE + 0.02);
        return LedgeSearch.holds(LooseBody.blocks(player), ledge, player.getX() + right.x() * far, player.getZ() + right.z() * far) ? side : 0;
    }

    /** Called as the move is accepted, before it is booked. */
    static void begins(LocalPlayer player, MobilityMove move, MobilityFacts facts) {
        MobilityState state = MobilityAttachments.state(player);
        switch (move) {
            case LEDGE -> {
                state.stopGliding();
                LooseBody.soundOfGrab(player, LooseBody.block(player, facts.ledge().wall(), facts.ledge().top()));
            }
            case CLIMB_UP -> {
                Ledge ledge = state.grip().held();
                LooseBody.soundOfTouch(player, LooseBody.block(player, ledge.wall(), ledge.top()));
            }
            case VAULT -> LooseBody.soundOfTouch(player, player.getOnPos());
            case LEDGE_JUMP -> {
                Wall wall = state.grip().held().wall();
                Dir w = WallJump.launch(0, 0, wall, ServerConfig.tuning().moves().wallJumpPush());
                player.setDeltaMovement(w.x(), ServerConfig.tuning().moves().wallJumpUp(), w.z());
                LooseBody.soundOfTouch(player, player.blockPosition().offset(-wall.nx(), 0, -wall.nz()));
                player.playSound(SoundEvents.PHANTOM_FLAP, 0.3F, 1.8F);
                MobilityGestures.wallJump(player, wall.normal());
            }
            default -> throw new IllegalArgumentException("not of the hands: " + move);
        }
    }

    /** The server did not let them, or put an end to it: they fall from where they are. */
    static void refused(LocalPlayer player, MobilityMove move) {
        Stance stance = stance();
        if (stance == move.stance() || move == MobilityMove.LEDGE && stance == Stance.CLIMB_UP) {
            told = false;
            letGo(player);
        }
    }

    /** The fingers find no hold, and two threads of the veil come off. */
    private static void slip(LocalPlayer player, Ledge ledge) {
        if (slipped > 0) {
            return;
        }
        slipped = SLIP_EVERY;
        RandomSource random = player.getRandom();
        BlockParticleOption veil = new BlockParticleOption(ParticleTypes.FALLING_DUST, RuinRegistry.ASH_VEIL.get().defaultBlockState());
        Wall wall = ledge.wall();
        BlockPos hands = LooseBody.block(player, wall, ledge.top());
        for (int strand = -1; strand <= 1; strand += 2) {
            for (int i = 0; i < 4; i++) {
                double along = strand * 0.22 + (random.nextDouble() - 0.5) * 0.05;
                double x = wall.nx() != 0 ? ledge.face() + wall.nx() * 0.06 : player.getX() + along;
                double z = wall.nz() != 0 ? ledge.face() + wall.nz() * 0.06 : player.getZ() + along;
                player.level().addParticle(veil, x, ledge.top() - 0.08 * i, z, 0, 0, 0);
            }
        }
        player.playSound(SoundEvents.WOOL_HIT, 0.5F, 0.7F);
        LooseBody.soundOfTouch(player, hands);
        if (!explained) {
            explained = true;
            player.displayClientMessage(Component.translatable("notice.doomforge.smooth_veil"), true);
        }
    }
}
