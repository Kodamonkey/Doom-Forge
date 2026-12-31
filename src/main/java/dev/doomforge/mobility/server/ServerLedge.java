package dev.doomforge.mobility.server;

import dev.doomforge.combat.CombatAttachments;
import dev.doomforge.combat.Silence;
import dev.doomforge.combat.core.Footwork;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.foe.Alertness;
import dev.doomforge.mobility.LooseBody;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.Grip;
import dev.doomforge.mobility.core.Ledge;
import dev.doomforge.mobility.core.LedgeSearch;
import dev.doomforge.mobility.core.MobilityFacts;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.core.MobilityState;
import dev.doomforge.mobility.core.RejectReason;
import dev.doomforge.mobility.core.SmoothZones;
import dev.doomforge.mobility.core.Stance;
import dev.doomforge.mobility.core.StanceRules;
import dev.doomforge.mobility.core.Vault;
import dev.doomforge.path.SmoothGround;
import dev.doomforge.stamina.Stamina;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The server's part of hanging from edges and going over low walls. It never moves the player: it only says no. */
public final class ServerLedge {
    /** Ticks that a fight has to be known for here before it costs: the player has to know of it too. */
    private static final int FIGHT_KNOWN = 4;
    private static final int LOOKS_AT_RUINS_EVERY = 20;
    /** Whoever left while hanging comes back in the air. */
    private static final int SOFT_RETURN = 40;
    private static final double GRAVITY = 0.08;

    private ServerLedge() {
    }

    /** The same search that the player's side has just made, with room for what the two may be apart. */
    static MobilityFacts look(ServerPlayer player, MobilityMove move, Dir way, MobilityFacts facts) {
        if (!LooseBody.works(player)) {
            return facts;
        }
        if (move == MobilityMove.LEDGE) {
            double vy = player.getKnownMovement().y;
            Ledge ledge = LedgeSearch.find(LooseBody.blocks(player), player.getX(), player.getY(), player.getZ(),
                    vy < 0 ? vy - GRAVITY : vy, way, LedgeSearch.SLACK, MobilityAttachments.state(player).grip().last());
            return facts.withLedge(ledge, ledge != null && LooseBody.smooth(player, ledge));
        }
        return move != MobilityMove.VAULT ? facts : facts.withVault(
                Vault.look(LooseBody.blocks(player), player.getX(), player.getY(), player.getZ(), way));
    }

    /** What the others hear. */
    static void begins(ServerPlayer player, MobilityMove move) {
        Ledge ledge = MobilityAttachments.state(player).grip().last();
        switch (move) {
            case LEDGE -> LooseBody.soundOfGrab(player, LooseBody.block(player, ledge.wall(), ledge.top()));
            case CLIMB_UP -> LooseBody.soundOfTouch(player, LooseBody.block(player, ledge.wall(), ledge.top()));
            case VAULT -> LooseBody.soundOfTouch(player, player.getOnPos());
            default -> throw new IllegalArgumentException("nobody hears it here: " + move);
        }
    }

    /** Every tick, before what the feet do is told to everybody. */
    static void tick(ServerPlayer player) {
        boolean works = LooseBody.works(player);
        SmoothZones zones = player.getData(MobilityAttachments.SMOOTH);
        if (!works) {
            if (zones != SmoothZones.NONE && !zones.all().isEmpty()) {
                player.setData(MobilityAttachments.SMOOTH, SmoothZones.NONE);
            }
        } else if (player.tickCount % LOOKS_AT_RUINS_EVERY == 1) {
            SmoothZones now = SmoothGround.around(player);
            if (!now.equals(zones)) {
                player.setData(MobilityAttachments.SMOOTH, now);
            }
        }
        boolean fight = (works || Silence.works(player)) && Alertness.inFight(player);
        if (player.getData(MobilityAttachments.FOUGHT) != fight) {
            player.setData(MobilityAttachments.FOUGHT, fight);
        }
        MobilityState state = MobilityAttachments.state(player);
        Grip grip = state.grip();
        grip.fought(fight);
        long now = player.level().getGameTime();
        Footwork feet = CombatAttachments.data(player).feet;
        Stance stance = feet.stance(now);
        if (stance != Stance.LEDGE) {
            grip.letGo(now);
        } else {
            Ledge ledge = grip.held();
            boolean known = grip.foughtFor() > FIGHT_KNOWN;
            RejectReason over = ledge == null || !works || !LooseBody.stillHolds(player, ledge) ? RejectReason.NO_EDGE
                    : !grip.lasts(known, FIGHT_KNOWN) || !Stamina.state(player).spend(
                            StanceRules.of(stance).upkeep().perTick(known), ServerConfig.tuning().serverTimingSlack(), Stamina.tuning(player))
                    ? RejectReason.NO_STAMINA : null;
            if (over != null) {
                feet.endStance();
                grip.letGo(now);
                Stamina.sync(player);
                ServerMobility.reject(player, MobilityMove.LEDGE, over, state.flight());
                return;
            }
        }
        if (stance == Stance.LEDGE || stance == Stance.CLIMB_UP || stance == Stance.VAULT) {
            ServerMobility.fallSpeed(player, 0);
            player.resetFallDistance();
            player.connection.aboveGroundTickCount = 0; // Not a cheater: the hands hold them.
        }
    }

    /** The player's side holds nothing any more. */
    public static void letGo(ServerPlayer player) {
        long now = player.level().getGameTime();
        Footwork feet = CombatAttachments.data(player).feet;
        if (feet.stance(now) == Stance.LEDGE) {
            feet.endStance();
        }
        MobilityAttachments.state(player).grip().letGo(now);
    }

    /** A blow that gets through makes them let go. One that they parry never comes here. */
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0
                || event.getSource().getEntity() == null && event.getSource().getDirectEntity() == null) {
            return;
        }
        long now = player.level().getGameTime();
        Footwork feet = CombatAttachments.data(player).feet;
        Stance stance = feet.stance(now);
        if (feet.hurt(now)) {
            MobilityState state = MobilityAttachments.state(player);
            state.grip().letGo(now);
            ServerMobility.reject(player, stance == Stance.LEDGE ? MobilityMove.LEDGE : stance == Stance.CLIMB_UP ? MobilityMove.CLIMB_UP
                    : MobilityMove.VAULT, RejectReason.BAD_STATE, state.flight());
        }
    }

    /**
     * Nothing of an edge is saved. Whoever comes back in the air without having fallen was held by something: this one
     * fall does not hurt for a while.
     */
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && LooseBody.works(player) && !player.onGround()
                && player.fallDistance == 0 && !player.getAbilities().flying) {
            MobilityAttachments.state(player).fallsSoftly(player.level().getGameTime() + SOFT_RETURN);
        }
    }
}
