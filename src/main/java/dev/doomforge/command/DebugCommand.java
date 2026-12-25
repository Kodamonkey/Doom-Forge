package dev.doomforge.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.doomforge.config.ServerConfig;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityTicker;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.server.ServerMobility;
import dev.doomforge.sorcery.FarnessField;
import dev.doomforge.sorcery.SorceryAttachments;
import dev.doomforge.sorcery.SorceryStats;
import dev.doomforge.sorcery.core.CastDecision;
import dev.doomforge.sorcery.core.SorceryState;
import dev.doomforge.sorcery.core.SorceryTuning;
import dev.doomforge.sorcery.core.Spell;
import dev.doomforge.sorcery.core.Vec;
import dev.doomforge.sorcery.server.ServerFarness;
import dev.doomforge.sorcery.server.ServerSorcery;
import dev.doomforge.stamina.Stamina;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /doomforge debug ...}: developer commands, permission level 2, players only. */
public final class DebugCommand {
    private DebugCommand() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> debug = Commands.literal("debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(DebugCommand::status))
                .then(Commands.literal("drain")
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                .executes(DebugCommand::drain)))
                .then(Commands.literal("move")
                        .then(Commands.literal("double_jump")
                                .executes(context -> move(context, MobilityMove.DOUBLE_JUMP)))
                        .then(Commands.literal("dash")
                                .executes(context -> move(context, MobilityMove.DASH)))
                        .then(Commands.literal("wall_jump")
                                .executes(context -> move(context, MobilityMove.WALL_JUMP))))
                .then(Commands.literal("essence")
                        .then(Commands.literal("status").executes(DebugCommand::essenceStatus))
                        .then(Commands.literal("set")
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                        .executes(DebugCommand::essenceSet))))
                .then(Commands.literal("cast")
                        .then(Commands.literal("bolt").executes(context -> cast(context, Spell.BOLT)))
                        .then(Commands.literal("aegis").executes(context -> cast(context, Spell.AEGIS)))
                        .then(Commands.literal("repulsion")
                                .executes(context -> cast(context, Spell.REPULSION)))
                        .then(Commands.literal("farness").executes(context -> cast(context, Spell.FARNESS)))
                        .then(Commands.literal("convergence")
                                .executes(context -> cast(context, Spell.CONVERGENCE)))
                        .then(Commands.literal("arcane_edge")
                                .executes(context -> cast(context, Spell.ARCANE_EDGE))));
        dispatcher.register(Commands.literal("doomforge").then(debug));
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String text = String.format(Locale.ROOT,
                "stamina=%.2f/%.2f regenDelay=%d lastLanding=%d now=%d",
                Stamina.state(player).amount(),
                Stamina.tuning(player).max(),
                Stamina.state(player).regenDelay(),
                MobilityTicker.lastServerLanding(player),
                player.level().getGameTime());
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int drain(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        float amount = FloatArgumentType.getFloat(context, "amount");
        boolean consumed = Stamina.spend(player, amount);
        context.getSource().sendSuccess(() -> Component.literal("consumed=" + consumed), false);
        return consumed ? 1 : 0;
    }

    private static int move(CommandContext<CommandSourceStack> context, MobilityMove move)
            throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Decision decision = ServerMobility.request(player, move, Dir.ZERO, MobilityAttachments.state(player).flight());
        String text = decision.accepted() ? "accepted" : decision.reason().name();
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return decision.accepted() ? 1 : 0;
    }

    /**
     * Casts with the player's own look and no charge, through the same path as the network. Convergence,
     * which cannot go uncharged, goes at its strongest. Farness has no key to let go: it stays up until
     * the essence runs out or it is cast again.
     */
    private static int cast(CommandContext<CommandSourceStack> context, Spell spell) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Vec3 look = player.getViewVector(1.0F);
        if (spell == Spell.FARNESS && FarnessField.isUp(player)) {
            ServerFarness.drop(player);
            context.getSource().sendSuccess(() -> Component.literal("dropped"), false);
            return 1;
        }
        int charge = 0;
        if (spell == Spell.CONVERGENCE) {
            charge = ServerConfig.sorcery().convergence().fullTicks();
            SorceryAttachments.charge(player).begin(spell, player.level().getGameTime() - charge);
        }
        CastDecision decision = ServerSorcery.cast(player, spell, charge, new Vec(look.x, look.y, look.z));
        String text = decision.accepted() ? "accepted" : decision.reason().name();
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return decision.accepted() ? 1 : 0;
    }

    private static int essenceStatus(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        SorceryState state = SorceryAttachments.state(player);
        String text = String.format(Locale.ROOT, "essence=%.2f/%.2f regenDelay=%d cooldowns=%s aegisTicks=%d farness=%b",
                state.essence(), SorceryStats.tuning(player).maxEssence(), state.regenDelay(),
                Arrays.toString(state.cooldownsCopy()), state.aegisTicks(), state.farnessUp());
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int essenceSet(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        SorceryTuning tuning = SorceryStats.tuning(player);
        SorceryState state = SorceryAttachments.state(player);
        state.setEssence(FloatArgumentType.getFloat(context, "amount"));
        state.clampTo(tuning);
        player.syncData(SorceryAttachments.STATE);
        String text = String.format(Locale.ROOT, "essence=%.2f/%.2f", state.essence(), tuning.maxEssence());
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
