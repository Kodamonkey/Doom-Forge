package dev.doomforge.murk;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.doomforge.murk.core.Blotch;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /doomforge debug murk ...}: developer commands, permission level 2, players only. */
final class MurkCommand {
    private MurkCommand() {
    }

    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("doomforge").then(Commands.literal("debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("murk")
                        .then(Commands.literal("status").executes(MurkCommand::status))
                        .then(Commands.literal("here").then(Commands.argument("radius", IntegerArgumentType.integer(5, 1000))
                                .executes(MurkCommand::here)))
                        .then(Commands.literal("natural").executes(context -> {
                            MurkWorld.force(context.getSource().getServer(), null);
                            return 1;
                        }))
                        .then(Commands.literal("golden").executes(context -> {
                            Murk.turnGolden(context.getSource().getServer());
                            return 1;
                        }))
                        .then(Commands.literal("reset").executes(context -> {
                            MurkWorld.reset(context.getSource().getServer());
                            return 1;
                        }))
                        .then(Commands.literal("breath").then(Commands.argument("seconds", IntegerArgumentType.integer(0))
                                .executes(MurkCommand::breath))))));
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String text = String.format(Locale.ROOT, "murk=%.2f golden=%b breath=%.0f ticks",
                Murk.veil(player.level(), player.getX(), player.getEyeY(), player.getZ()), Murk.golden(player.level()),
                MurkAttachments.breath(player).left());
        context.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    /** A blotch around the player, whatever the height. It lasts until the server stops. */
    private static int here(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        MurkWorld.force(context.getSource().getServer(), new Blotch(player.getX(), player.getZ(),
                IntegerArgumentType.getInteger(context, "radius"), player.getY() - 20, player.getY() + 18));
        return 1;
    }

    private static int breath(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        MurkAttachments.breath(player).set(20F * IntegerArgumentType.getInteger(context, "seconds"));
        player.syncData(MurkAttachments.BREATH);
        return 1;
    }
}
