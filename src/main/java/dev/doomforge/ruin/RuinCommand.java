package dev.doomforge.ruin;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /doomforge debug ruins survey <seeds>}: developer command, permission level 2. */
final class RuinCommand {
    private RuinCommand() {
    }

    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("doomforge").then(Commands.literal("debug")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("ruins").then(Commands.literal("survey")
                        .then(Commands.argument("seeds", IntegerArgumentType.integer(1, 2000))
                                .executes(RuinCommand::survey))))));
    }

    private static int survey(CommandContext<CommandSourceStack> context) {
        List<String> lines = RuinSurvey.of(context.getSource().getServer(), IntegerArgumentType.getInteger(context, "seeds"))
                .stream().map(RuinSurvey.Found::toString).toList();
        lines.forEach(line -> context.getSource().sendSuccess(() -> Component.literal(line), false));
        return lines.size();
    }
}
