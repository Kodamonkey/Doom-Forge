package dev.doomforge.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.doomforge.compat.epicfight.EpicFightBridge;
import dev.doomforge.mobility.MobilityAttachments;
import dev.doomforge.mobility.MobilityTicker;
import dev.doomforge.mobility.core.Decision;
import dev.doomforge.mobility.core.Dir;
import dev.doomforge.mobility.core.MobilityMove;
import dev.doomforge.mobility.server.ServerMobility;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
                        .then(Commands.literal("air_dash")
                                .executes(context -> move(context, MobilityMove.AIR_DASH))));
        dispatcher.register(Commands.literal("doomforge").then(debug));
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String text = String.format(Locale.ROOT,
                "stamina=%.2f/%.2f costMultiplier=%.2f battleMode=%b movementLocked=%b nativeAirJump=%b"
                        + " lastLanding=%d now=%d",
                EpicFightBridge.stamina(player),
                EpicFightBridge.maxStamina(player),
                EpicFightBridge.costMultiplier(player),
                EpicFightBridge.isBattleMode(player),
                EpicFightBridge.isMovementLocked(player),
                EpicFightBridge.hasNativeAirJump(player),
                MobilityTicker.lastServerLanding(player),
                player.level().getGameTime());
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int drain(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        float amount = FloatArgumentType.getFloat(context, "amount");
        boolean consumed = EpicFightBridge.consumeStamina(player, amount);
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
}
